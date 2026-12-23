-- =============================================================================
-- SAKINAH — Migrasi 5 Paket Keanggotaan & Moderasi Obrolan (Supabase PostgreSQL)
-- Jalankan skrip ini di Supabase SQL Editor jika database Sakinah sudah ada
-- sebelumnya. Skrip bersifat idempoten dan aman dijalankan ulang.
-- =============================================================================

alter table public.profiles
    add column if not exists chat_warning_count integer not null default 0;

alter table public.profiles
    add column if not exists is_chat_blocked boolean not null default false;

alter table public.profiles
    add column if not exists chat_blocked_reason text not null default '';

-- Perbarui check constraint plan_tier pada profiles (5 paket: free, member_50, member_100, member, vip)
do $$
declare
    v_con text;
begin
    for v_con in
        select conname
        from pg_constraint
        where conrelid = 'public.profiles'::regclass
          and contype = 'c'
          and pg_get_constraintdef(oid) ilike '%plan_tier%'
    loop
        execute format('alter table public.profiles drop constraint if exists %I', v_con);
    end loop;
end
$$;

alter table public.profiles
    add constraint profiles_plan_tier_check
    check (plan_tier in ('free', 'member_50', 'member_100', 'member', 'vip'));

-- Perbarui check constraint target_tier pada payment_orders
do $$
declare
    v_con text;
begin
    for v_con in
        select conname
        from pg_constraint
        where conrelid = 'public.payment_orders'::regclass
          and contype = 'c'
          and pg_get_constraintdef(oid) ilike '%target_tier%'
    loop
        execute format('alter table public.payment_orders drop constraint if exists %I', v_con);
    end loop;
end
$$;

alter table public.payment_orders
    add constraint payment_orders_target_tier_check
    check (target_tier in ('member_50', 'member_100', 'member', 'vip'));

-- Hapus overload lama admin_update_participant (4 argumen) agar tidak bentrok dengan versi 5 argumen
drop function if exists public.admin_update_participant(uuid, boolean, text, boolean);

-- Setelah menjalankan skrip migrasi ini, jalankan pula bagian fungsi, trigger,
-- dan RLS terbaru dari file supabase/sakinah-schema.sql.
