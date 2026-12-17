package org.ucb.cashin.burbuja

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import org.ucb.cashin.R
import org.ucb.cashin.model.TipoRegistro
import org.ucb.cashin.rapido.AnotarRapido
import java.lang.ref.WeakReference
import kotlin.math.hypot

/**
 * La burbuja de Cashi: flota sobre cualquier app y, al tocarla, abre la hoja de anotar rápido.
 * Se arrastra a cualquier altura y se pega al borde más cercano; soltarla sobre la X de abajo
 * la esconde. Android exige una notificación fija mientras está activa (sin sonido).
 */
class ServicioBurbuja : Service() {

    private lateinit var ventanas: WindowManager
    private var burbuja: View? = null
    private var zonaCerrar: View? = null
    private var circuloCerrar: View? = null
    private lateinit var posicion: WindowManager.LayoutParams
    private var animacion: ValueAnimator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ventanas = getSystemService(WindowManager::class.java)
        instancia = WeakReference(this)
        crearCanal()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Android pide mostrar la notificación enseguida, incluso si se va a cerrar.
        ponerEnPrimerPlano()
        if (intent?.action == ACCION_OCULTAR || !AjustesBurbuja.tienePermiso(this)) {
            if (intent?.action == ACCION_OCULTAR) AjustesBurbuja.guardarActiva(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        if (burbuja == null) agregarBurbuja()
        return START_STICKY
    }

    override fun onDestroy() {
        animacion?.cancel()
        quitar(burbuja)
        quitar(zonaCerrar)
        burbuja = null
        zonaCerrar = null
        if (instancia?.get() === this) instancia = null
        super.onDestroy()
    }

    // ------------------------------------------------------------------ Notificación

    private fun crearCanal() {
        val canal = NotificationChannel(CANAL, getString(R.string.burbuja_canal), NotificationManager.IMPORTANCE_LOW)
            .apply { description = getString(R.string.burbuja_canal_desc) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    private fun ponerEnPrimerPlano() {
        val anotar = PendingIntent.getActivity(
            this, CODIGO_ANOTAR, AnotarRapido.intento(this, TipoRegistro.GASTO),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val ocultar = PendingIntent.getService(
            this, CODIGO_OCULTAR, Intent(this, ServicioBurbuja::class.java).setAction(ACCION_OCULTAR),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notificacion = NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(getColor(R.color.naranja))
            .setContentTitle(getString(R.string.burbuja_notif_titulo))
            .setContentText(getString(R.string.burbuja_notif_texto))
            .setContentIntent(anotar)
            .addAction(0, getString(R.string.burbuja_notif_anotar), anotar)
            .addAction(0, getString(R.string.burbuja_notif_ocultar), ocultar)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        val tipo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, ID_NOTIFICACION, notificacion, tipo)
    }

    // ------------------------------------------------------------------ Burbuja

    @SuppressLint("ClickableViewAccessibility") // el toque simple llama a performClick()
    private fun agregarBurbuja() {
        val tamano = dp(TAMANO_DP)
        val vista = FrameLayout(this).apply {
            // Anillo naranja alrededor del ícono de Cashi, como en la simulación aprobada.
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(getColor(R.color.naranja))
            }
            val borde = dp(3)
            setPadding(borde, borde, borde, borde)
            addView(
                ImageView(context).apply {
                    setImageResource(R.mipmap.ic_launcher_round)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
            )
            contentDescription = getString(R.string.burbuja_descripcion)
            setOnClickListener { abrirAnotar() }
        }

        val (ancho, alto) = tamanoPantalla()
        posicion = parametros(tamano, tamano).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ancho - tamano
            y = alto / 3
        }

        val umbral = ViewConfiguration.get(this).scaledTouchSlop
        var inicioX = 0
        var inicioY = 0
        var toqueX = 0f
        var toqueY = 0f
        var arrastrando = false

        vista.setOnTouchListener { v, evento ->
            when (evento.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    animacion?.cancel()
                    inicioX = posicion.x
                    inicioY = posicion.y
                    toqueX = evento.rawX
                    toqueY = evento.rawY
                    arrastrando = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = evento.rawX - toqueX
                    val dy = evento.rawY - toqueY
                    if (!arrastrando && hypot(dx, dy) > umbral) {
                        arrastrando = true
                        mostrarZonaCerrar()
                    }
                    if (arrastrando) {
                        posicion.x = inicioX + dx.toInt()
                        posicion.y = inicioY + dy.toInt()
                        actualizar(v)
                        resaltarZona(estaSobreCerrar(evento.rawX, evento.rawY))
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (!arrastrando) {
                        v.performClick()
                    } else {
                        val cerrar = estaSobreCerrar(evento.rawX, evento.rawY)
                        quitarZonaCerrar()
                        if (cerrar) {
                            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            AjustesBurbuja.guardarActiva(this, false)
                            stopSelf()
                        } else {
                            pegarAlBorde(v)
                        }
                    }
                }
                MotionEvent.ACTION_CANCEL -> if (arrastrando) {
                    quitarZonaCerrar()
                    pegarAlBorde(v)
                }
            }
            true
        }

        ventanas.addView(vista, posicion)
        burbuja = vista
    }

    private fun abrirAnotar() {
        startActivity(AnotarRapido.intento(this, TipoRegistro.GASTO))
    }

    /** Se acomoda sola al borde izquierdo o derecho más cercano, sin salirse de la pantalla. */
    private fun pegarAlBorde(vista: View) {
        val (ancho, alto) = tamanoPantalla()
        val tamano = dp(TAMANO_DP)
        val destinoX = if (posicion.x + tamano / 2 < ancho / 2) 0 else ancho - tamano
        posicion.y = posicion.y.coerceIn(dp(MARGEN_DP), (alto - tamano - dp(MARGEN_DP)).coerceAtLeast(dp(MARGEN_DP)))
        animacion = ValueAnimator.ofInt(posicion.x, destinoX).apply {
            duration = DURACION_PEGADO_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                posicion.x = it.animatedValue as Int
                actualizar(vista)
            }
            start()
        }
    }

    private fun actualizar(vista: View) {
        if (vista.isAttachedToWindow) ventanas.updateViewLayout(vista, posicion)
    }

    // ------------------------------------------------------------------ La X para esconderla

    private fun mostrarZonaCerrar() {
        if (zonaCerrar != null) return
        val circulo = FrameLayout(this).apply {
            setBackgroundResource(R.drawable.burbuja_zona_cerrar)
            addView(
                ImageView(context).apply { setImageResource(R.drawable.ic_burbuja_cerrar) },
                FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER),
            )
        }
        val zona = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(circulo, LinearLayout.LayoutParams(dp(TAMANO_CERRAR_DP), dp(TAMANO_CERRAR_DP)))
            addView(
                TextView(context).apply {
                    text = getString(R.string.burbuja_soltar)
                    setTextColor(getColor(R.color.blanco))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    typeface = Typeface.DEFAULT_BOLD
                    setShadowLayer(6f, 0f, 1f, getColor(R.color.negro_sombra))
                    setPadding(0, dp(6), 0, 0)
                },
            )
        }
        val parametrosZona = parametros(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, tocable = false).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(MARGEN_CERRAR_DP)
        }
        ventanas.addView(zona, parametrosZona)
        zonaCerrar = zona
        circuloCerrar = circulo
    }

    private fun quitarZonaCerrar() {
        quitar(zonaCerrar)
        zonaCerrar = null
        circuloCerrar = null
    }

    private fun estaSobreCerrar(x: Float, y: Float): Boolean {
        val circulo = circuloCerrar ?: return false
        if (circulo.width == 0) return false
        val lugar = IntArray(2)
        circulo.getLocationOnScreen(lugar)
        val centroX = lugar[0] + circulo.width / 2f
        val centroY = lugar[1] + circulo.height / 2f
        return hypot(x - centroX, y - centroY) < dp(DISTANCIA_CERRAR_DP)
    }

    private fun resaltarZona(encima: Boolean) {
        val escala = if (encima) 1.2f else 1f
        circuloCerrar?.animate()?.scaleX(escala)?.scaleY(escala)?.setDuration(120)?.start()
    }

    // ------------------------------------------------------------------ Utilidades

    private fun parametros(ancho: Int, alto: Int, tocable: Boolean = true) = WindowManager.LayoutParams(
        ancho,
        alto,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            (if (tocable) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
        PixelFormat.TRANSLUCENT,
    )

    private fun tamanoPantalla(): Pair<Int, Int> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val limites = ventanas.currentWindowMetrics.bounds
            limites.width() to limites.height()
        } else {
            resources.displayMetrics.widthPixels to resources.displayMetrics.heightPixels
        }

    private fun quitar(vista: View?) {
        if (vista?.isAttachedToWindow == true) runCatching { ventanas.removeView(vista) }
    }

    private fun dp(valor: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, valor.toFloat(), resources.displayMetrics).toInt()

    companion object {
        private const val CANAL = "burbuja_cashi"
        private const val ID_NOTIFICACION = 4210
        private const val CODIGO_ANOTAR = 4211
        private const val CODIGO_OCULTAR = 4212
        private const val ACCION_OCULTAR = "org.ucb.cashin.burbuja.OCULTAR"

        private const val TAMANO_DP = 60
        private const val TAMANO_CERRAR_DP = 68
        private const val MARGEN_DP = 24
        private const val MARGEN_CERRAR_DP = 48
        private const val DISTANCIA_CERRAR_DP = 80
        private const val DURACION_PEGADO_MS = 220L

        /** El servicio en marcha (si lo está). Débil para no retenerlo después de cerrarse. */
        private var instancia: WeakReference<ServicioBurbuja>? = null

        val estaActiva: Boolean get() = instancia?.get() != null

        /** Mientras la hoja de anotar está abierta, la burbuja no estorba. */
        fun esconder() {
            instancia?.get()?.burbuja?.visibility = View.GONE
        }

        fun mostrar() {
            instancia?.get()?.burbuja?.visibility = View.VISIBLE
        }
    }
}
