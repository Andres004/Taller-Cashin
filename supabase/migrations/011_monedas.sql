-- =====================================================================================
-- Cashin · 011 · Monedas favoritas (anotar en otras monedas)
-- 1. perfil.monedas_favoritas: hasta 2 monedas que salen junto a Bs en Anotar.
-- 2. registro.moneda_original / monto_original: si se anotó en otra moneda, cuál y cuánto.
--    registro.monto SIGUE siempre en bolivianos: vistas, XP, metas y reportes no cambian.
-- El tipo de cambio NO se guarda aquí: la app lo pide una vez al día a una API y lo guarda
-- en el teléfono. Ejecutar después de 001 a 010. No cambia las migraciones anteriores.
-- =====================================================================================

-- 1. Monedas favoritas -----------------------------------------------------------------
alter table public.perfil
  add column if not exists monedas_favoritas text[] not null default '{USD}';
do $$ begin
  alter table public.perfil add constraint perfil_monedas_favoritas_max2
    check (cardinality(monedas_favoritas) <= 2);
exception when duplicate_object then null; end $$;

-- La app solo puede cambiar estas columnas (se agrega monedas_favoritas a las de la 010).
revoke update on public.perfil from anon, authenticated;
grant update (nombre, moneda, avatar, dia_cobro, monedas_favoritas) on public.perfil to authenticated;

-- 2. Moneda original de cada anotación ---------------------------------------------------
alter table public.registro
  add column if not exists moneda_original char(3),
  add column if not exists monto_original  numeric(14,2);
do $$ begin
  alter table public.registro add constraint registro_moneda_original_valida
    check (
      (moneda_original is null and monto_original is null)
      or (moneda_original is not null and monto_original > 0)
    );
exception when duplicate_object then null; end $$;
