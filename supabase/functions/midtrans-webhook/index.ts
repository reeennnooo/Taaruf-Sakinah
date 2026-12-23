// Supabase Edge Function: midtrans-webhook
// Menerima HTTP Notification dari Midtrans, memverifikasi tanda tangan SHA-512,
// memperbarui tabel payment_orders, dan mengaktifkan paket Member/VIP pada profiles.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.45.4";

const TIER_RANK: Record<string, number> = {
  free: 0,
  member_50: 1,
  member_100: 2,
  member: 3,
  vip: 4,
};

async function sha512Hex(input: string): Promise<string> {
  const bytes = new TextEncoder().encode(input);
  const hashBuffer = await crypto.subtle.digest("SHA-512", bytes);
  return Array.from(new Uint8Array(hashBuffer))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function timingSafeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function normalizeStatus(transactionStatus: string, fraudStatus?: string): string {
  if (transactionStatus === "capture") {
    return fraudStatus === "challenge" ? "pending" : "capture";
  }
  if (["settlement", "pending", "deny", "cancel", "expire", "failure"].includes(transactionStatus)) {
    return transactionStatus;
  }
  return "pending";
}

Deno.serve(async (req) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), {
      status: 405,
      headers: { "Content-Type": "application/json" },
    });
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const supabaseServiceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const midtransServerKey = Deno.env.get("MIDTRANS_SERVER_KEY") ?? "";

    if (!supabaseUrl || !supabaseServiceRoleKey || !midtransServerKey) {
      return new Response(JSON.stringify({ error: "Server configuration incomplete" }), {
        status: 500,
        headers: { "Content-Type": "application/json" },
      });
    }

    const payload = await req.json();
    const orderId = String(payload.order_id ?? "");
    const statusCode = String(payload.status_code ?? "");
    const grossAmount = String(payload.gross_amount ?? "");
    const signatureKey = String(payload.signature_key ?? "").toLowerCase();
    const transactionStatus = String(payload.transaction_status ?? "pending");
    const fraudStatus = payload.fraud_status ? String(payload.fraud_status) : undefined;
    const paymentType = payload.payment_type ? String(payload.payment_type) : null;

    if (!orderId || !statusCode || !grossAmount || !signatureKey) {
      return new Response(JSON.stringify({ error: "Payload notifikasi Midtrans tidak lengkap" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }

    const expectedSignature = await sha512Hex(
      `${orderId}${statusCode}${grossAmount}${midtransServerKey}`,
    );

    if (!timingSafeEqual(expectedSignature, signatureKey)) {
      console.warn("Invalid Midtrans signature for order:", orderId);
      return new Response(JSON.stringify({ error: "Invalid signature" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    const adminClient = createClient(supabaseUrl, supabaseServiceRoleKey);

    const { data: order, error: orderError } = await adminClient
      .from("payment_orders")
      .select("id, order_id, user_id, target_tier, amount, status")
      .eq("order_id", orderId)
      .single();

    if (orderError || !order) {
      return new Response(JSON.stringify({ error: "Order not found" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    const paidAmount = Math.round(Number(grossAmount));
    if (paidAmount !== order.amount) {
      console.warn(`Amount mismatch for ${orderId}: expected ${order.amount}, got ${paidAmount}`);
      return new Response(JSON.stringify({ error: "Amount mismatch" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }

    const nextStatus = normalizeStatus(transactionStatus, fraudStatus);

    const { error: updateOrderError } = await adminClient
      .from("payment_orders")
      .update({
        status: nextStatus,
        payment_type: paymentType,
        raw_notification: payload,
      })
      .eq("id", order.id);

    if (updateOrderError) {
      console.error("Failed updating payment_orders:", updateOrderError);
      return new Response(JSON.stringify({ error: "Failed to update payment order" }), {
        status: 500,
        headers: { "Content-Type": "application/json" },
      });
    }

    if (nextStatus === "settlement" || nextStatus === "capture") {
      const { data: profile } = await adminClient
        .from("profiles")
        .select("plan_tier")
        .eq("id", order.user_id)
        .single();

      const currentRank = TIER_RANK[profile?.plan_tier ?? "free"] ?? 0;
      const targetRank = TIER_RANK[order.target_tier] ?? 0;

      if (targetRank > currentRank) {
        const { error: upgradeError } = await adminClient
          .from("profiles")
          .update({ plan_tier: order.target_tier })
          .eq("id", order.user_id);

        if (upgradeError) {
          console.error("Failed upgrading profile plan_tier:", upgradeError);
          return new Response(JSON.stringify({ error: "Failed to upgrade plan_tier" }), {
            status: 500,
            headers: { "Content-Type": "application/json" },
          });
        }
      }
    }

    return new Response(
      JSON.stringify({ received: true, order_id: orderId, status: nextStatus }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  } catch (err) {
    console.error("Webhook error:", err);
    return new Response(JSON.stringify({ error: "Internal server error" }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }
});
