-- =============================================================================
-- MIGRASI SUPER ADMIN SAKINAH (Aman dijalankan pada database yang sudah ada)
-- Jalankan skrip ini di Supabase SQL Editor bila Anda sebelumnya sudah
-- menjalankan sakinah-schema.sql versi awal.
-- =============================================================================

alter table public.profiles
    add column if not exists role text not null default 'user'
    check (role in ('user', 'super_admin'));

create index if not exists idx_profiles_role_explore
    on public.profiles (role, gender, is_active, last_active_at desc);

create or replace function public.is_super_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.profiles p
        where p.id = auth.uid()
          and p.role = 'super_admin'
    );
$$;

create or replace function public.admin_get_participant_emails()
returns table (
    user_id uuid,
    email text
)
language plpgsql
stable
security definer
set search_path = public, auth
as $$
begin
    if not public.is_super_admin() then
        raise exception 'Akses ditolak: hanya Super Admin yang dapat melihat email peserta.'
            using errcode = '42501';
    end if;

    return query
    select u.id as user_id, coalesce(u.email, '')::text as email
    from auth.users u
    join public.profiles p on p.id = u.id
    where p.role = 'user';
end;
$$;

create or replace function public.admin_update_participant(
    p_user_id uuid,
    p_is_verified boolean,
    p_plan_tier text,
    p_is_active boolean
)
returns public.profiles
language plpgsql
security definer
set search_path = public
as $$
declare
    v_updated public.profiles;
begin
    if not public.is_super_admin() then
        raise exception 'Akses ditolak: hanya Super Admin yang dapat mengelola akun peserta.'
            using errcode = '42501';
    end if;

    if p_plan_tier not in ('free', 'member', 'vip') then
        raise exception 'Paket keanggotaan tidak valid: %', p_plan_tier;
    end if;

    update public.profiles
    set
        is_verified = p_is_verified,
        plan_tier = p_plan_tier,
        is_active = p_is_active,
        updated_at = now()
    where id = p_user_id
      and role = 'user'
    returning * into v_updated;

    if v_updated.id is null then
        raise exception 'Data peserta tidak ditemukan.';
    end if;

    return v_updated;
end;
$$;

create or replace function public.admin_resolve_report(
    p_report_id uuid,
    p_status text
)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    if not public.is_super_admin() then
        raise exception 'Akses ditolak: hanya Super Admin yang dapat menindaklanjuti laporan.'
            using errcode = '42501';
    end if;

    if p_status not in ('pending', 'reviewed', 'resolved') then
        raise exception 'Status laporan tidak valid: %', p_status;
    end if;

    update public.reports
    set status = p_status
    where id = p_report_id;
end;
$$;

grant execute on function public.is_super_admin() to authenticated;
grant execute on function public.admin_get_participant_emails() to authenticated;
grant execute on function public.admin_update_participant(uuid, boolean, text, boolean) to authenticated;
grant execute on function public.admin_resolve_report(uuid, text) to authenticated;

create or replace function public.protect_profile_privileged_fields()
returns trigger
language plpgsql
as $$
declare
    v_role text := coalesce(current_setting('role', true), '');
begin
    if v_role <> 'service_role' and current_user not in ('postgres', 'supabase_admin') then
        if tg_op = 'INSERT' then
            new.role := 'user';
            new.plan_tier := 'free';
            new.is_verified := false;
        elsif tg_op = 'UPDATE' then
            if new.role is distinct from old.role then
                raise exception 'Perubahan peran akun hanya dapat dilakukan melalui administrator database.'
                    using errcode = '42501';
            end if;
            if new.plan_tier is distinct from old.plan_tier then
                raise exception 'Perubahan paket keanggotaan hanya dapat dilakukan melalui verifikasi pembayaran server.'
                    using errcode = '42501';
            end if;
            if new.is_verified is distinct from old.is_verified then
                raise exception 'Status terverifikasi hanya dapat diubah oleh tim verifikasi Sakinah.'
                    using errcode = '42501';
            end if;
        end if;
    end if;

    new.updated_at := now();
    return new;
end;
$$;

drop policy if exists "profiles_select_visible" on public.profiles;
create policy "profiles_select_visible"
    on public.profiles for select
    to authenticated
    using (
        id = auth.uid()
        or public.is_super_admin()
        or (
            role = 'user'
            and not public.is_blocked_between(auth.uid(), id)
            and (
                is_active = true
                or public.is_mutual_match(auth.uid(), id)
                or exists (
                    select 1 from public.likes l
                    where l.from_user_id = auth.uid() and l.to_user_id = public.profiles.id
                )
            )
        )
    );

drop policy if exists "likes_select_own_unblocked" on public.likes;
create policy "likes_select_own_unblocked"
    on public.likes for select
    to authenticated
    using (
        public.is_super_admin()
        or (
            (from_user_id = auth.uid() or to_user_id = auth.uid())
            and not public.is_blocked_between(from_user_id, to_user_id)
        )
    );

drop policy if exists "blocks_select_own" on public.blocks;
create policy "blocks_select_own"
    on public.blocks for select
    to authenticated
    using (blocker_id = auth.uid() or public.is_super_admin());

drop policy if exists "reports_select_own" on public.reports;
create policy "reports_select_own"
    on public.reports for select
    to authenticated
    using (reporter_id = auth.uid() or public.is_super_admin());

drop policy if exists "reports_update_super_admin" on public.reports;
create policy "reports_update_super_admin"
    on public.reports for update
    to authenticated
    using (public.is_super_admin())
    with check (public.is_super_admin());

drop policy if exists "payment_orders_select_own" on public.payment_orders;
create policy "payment_orders_select_own"
    on public.payment_orders for select
    to authenticated
    using (user_id = auth.uid() or public.is_super_admin());

-- Contoh menjadikan akun email tertentu sebagai Super Admin:
-- update public.profiles
-- set role = 'super_admin', is_verified = true, is_active = false
-- where id = (select id from auth.users where email = 'admin@sakinah.id');
