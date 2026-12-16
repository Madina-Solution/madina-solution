import { NextRequest, NextResponse } from "next/server";
import { db } from "@/db";
import { products, services } from "@/db/schema";
import { eq, and } from "drizzle-orm";
import { z } from "zod";
import type { ProductOption } from "@/db/schema";

export const dynamic = "force-dynamic";

const validateCartItemSchema = z.object({
  productId: z.string().uuid().optional(),
  serviceId: z.string().uuid().optional(),
  quantity: z.number().int().positive().max(100000, "Jumlah maksimal 100.000 per item"),
  selectedOptions: z.record(z.string(), z.string()),
}).refine((item) => Boolean(item.productId) !== Boolean(item.serviceId), {
  message: "Item harus mengacu ke produk atau layanan",
});

const validateCartSchema = z.object({
  items: z.array(validateCartItemSchema).min(1, "Keranjang kosong").max(50, "Maksimal 50 item per permintaan"),
});

function calculateTrustedUnitPrice(
  entityName: string,
  basePrice: number,
  options: ProductOption[],
  selectedOptions: Record<string, string>
): { ok: true; unitPrice: number } | { ok: false; error: string } {
  let unitPrice = basePrice;
  for (const option of options) {
    if (option.required && !selectedOptions[option.key]) {
      return { ok: false, error: `${entityName}: ${option.name} wajib dipilih` };
    }
    if ((option.type === "select" || option.type === "radio") && option.values) {
      const selectedValue = selectedOptions[option.key];
      if (selectedValue) {
        const optionVal = option.values.find((v) => v.value === selectedValue);
        if (!optionVal) {
          return { ok: false, error: `${entityName}: Nilai ${option.name} tidak valid` };
        }
        if (optionVal.priceModifier) unitPrice += optionVal.priceModifier;
      }
    }
  }
  return { ok: true, unitPrice };
}

export async function POST(request: NextRequest) {
  try {
    const body = await request.json();
    const parsed = validateCartSchema.safeParse(body);

    if (!parsed.success) {
      return NextResponse.json(
        { error: "Validasi gagal", details: parsed.error.issues },
        { status: 400 }
      );
    }

    const validatedItems = [];

    for (const item of parsed.data.items) {
      if (item.productId) {
        const [product] = await db
          .select({
            id: products.id,
            name: products.name,
            slug: products.slug,
            basePrice: products.basePrice,
            unit: products.unit,
            minOrder: products.minOrder,
            options: products.options,
          })
          .from(products)
          .where(and(eq(products.id, item.productId), eq(products.isActive, true)))
          .limit(1);

        if (!product) {
          return NextResponse.json(
            { error: `Produk tidak ditemukan: ${item.productId}` },
            { status: 400 }
          );
        }

        const minOrder = product.minOrder || 1;
        if (item.quantity < minOrder) {
          return NextResponse.json(
            { error: `${product.name}: Minimum order adalah ${minOrder} ${product.unit || "pcs"}` },
            { status: 400 }
          );
        }

        const price = calculateTrustedUnitPrice(
          product.name,
          Number(product.basePrice),
          (product.options || []) as ProductOption[],
          item.selectedOptions
        );
        if (!price.ok) return NextResponse.json({ error: price.error }, { status: 400 });

        validatedItems.push({
          productId: product.id,
          serviceId: null,
          productName: product.name,
          productSlug: product.slug,
          unit: product.unit || "pcs",
          quantity: item.quantity,
          unitPrice: price.unitPrice,
          subtotal: price.unitPrice * item.quantity,
          selectedOptions: item.selectedOptions,
        });
      } else if (item.serviceId) {
        const [service] = await db
          .select({
            id: services.id,
            name: services.name,
            slug: services.slug,
            startingPrice: services.startingPrice,
            options: services.options,
          })
          .from(services)
          .where(and(eq(services.id, item.serviceId), eq(services.isActive, true)))
          .limit(1);

        if (!service) {
          return NextResponse.json(
            { error: `Layanan tidak ditemukan: ${item.serviceId}` },
            { status: 400 }
          );
        }

        const price = calculateTrustedUnitPrice(
          service.name,
          Number(service.startingPrice || 0),
          (service.options || []) as ProductOption[],
          item.selectedOptions
        );
        if (!price.ok) return NextResponse.json({ error: price.error }, { status: 400 });

        validatedItems.push({
          productId: null,
          serviceId: service.id,
          productName: service.name,
          productSlug: service.slug,
          unit: "paket",
          quantity: item.quantity,
          unitPrice: price.unitPrice,
          subtotal: price.unitPrice * item.quantity,
          selectedOptions: item.selectedOptions,
        });
      }
    }

    const total = validatedItems.reduce((sum, item) => sum + item.subtotal, 0);

    return NextResponse.json({
      valid: true,
      items: validatedItems,
      subtotal: total,
      total,
    });
  } catch (error) {
    console.error("Cart validation error:", error);
    return NextResponse.json(
      { error: "Validasi gagal. Silakan coba lagi." },
      { status: 500 }
    );
  }
}
