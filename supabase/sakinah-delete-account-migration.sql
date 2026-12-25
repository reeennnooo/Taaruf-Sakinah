-- ============================================================================
-- Migrasi Supabase: Fitur Hapus Akun Permanen (Wajib Google Play Store)
-- ============================================================================

create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_uid uuid := auth.uid();
    v_role text;
    v_admin_count integer;
begin
    if v_uid is null then
        raise exception 'Sesi login diperlukan.';
    end if;

    select role into v_role from public.profiles where id = v_uid;
    if v_role = 'super_admin' then
        select count(*) into v_admin_count from public.profiles where role = 'super_admin';
        if v_admin_count <= 1 then
            raise exception 'Akun Super Admin terakhir tidak dapat dihapus.';
        end if;
    end if;

    delete from public.profiles where id = v_uid;
    delete from auth.users where id = v_uid;
end;
$$;

grant execute on function public.delete_my_account() to authenticated;
