import { and, desc, eq, inArray, isNull } from "drizzle-orm";
import { db } from "@/db";
import {
  media,
  productPricingTiers,
  products,
  services,
  type ProductOption,
  type ProductAdminMetadata,
} from "@/db/schema";

export type CheckoutLineInput = {
  productId?: string;
  serviceId?: string;
  quantity: number;
  selectedOptions: Record<string, string>;
  notes?: string;
};

export type ResolvedCheckoutLine = {
  productId: string | null;
  serviceId: string | null;
  kind: "product" | "service";
  name: string;
  quantity: number;
  unit: string;
  unitPrice: string;
  subtotal: string;
  unitPriceMinor: bigint;
  subtotalMinor: bigint;
  configuration: Record<string, string>;
  notes: string | undefined;
  designFiles: string[];
  fulfillmentType: "physical" | "digital" | "hybrid";
};

export class CheckoutResolutionError extends Error {
  constructor(
    readonly code: string,
    readonly status: number,
    message: string,
  ) {
    super(message);
    this.name = "CheckoutResolutionError";
  }
}

export function decimalToMinorUnits(value: string | number | null | undefined): bigint {
  if (value === null || value === undefined || value === "") return BigInt(0);

  if (typeof value === "number") {
    if (!Number.isFinite(value)) throw new Error("Invalid monetary value");
    return BigInt(Math.round(value * 100));
  }

  const normalized = value.trim();
  const match = /^(-?)(\d+)(?:\.(\d{1,2}))?$/.exec(normalized);
  if (!match) throw new Error("Invalid decimal monetary value");

  const sign = match[1] === "-" ? -BigInt(1) : BigInt(1);
  const whole = BigInt(match[2]);
  const fraction = BigInt((match[3] ?? "").padEnd(2, "0"));
  return sign * (whole * BigInt(100) + fraction);
}

export function minorUnitsToDecimal(value: bigint): string {
  const sign = value < BigInt(0) ? "-" : "";
  const absolute = value < BigInt(0) ? -value : value;
  const whole = absolute / BigInt(100);
  const fraction = String(absolute % BigInt(100)).padStart(2, "0");
  return `${sign}${whole}.${fraction}`;
}

function roundDivideHalfUp(numerator: bigint, denominator: bigint): bigint {
  if (denominator <= BigInt(0)) throw new Error("Invalid monetary denominator");
  if (numerator < BigInt(0)) return -roundDivideHalfUp(-numerator, denominator);
  return (numerator + denominator / BigInt(2)) / denominator;
}

export function calculateCouponDiscountMinor(
  subtotalMinor: bigint,
  discountType: string,
  discountValue: string | number,
  maxDiscount: string | number | null,
): bigint {
  const configured = decimalToMinorUnits(discountValue);
  if (configured <= BigInt(0)) return BigInt(0);

  let discount = discountType === "percentage"
    ? roundDivideHalfUp(subtotalMinor * configured, BigInt(10000))
    : configured;

  if (maxDiscount !== null) {
    const maximum = decimalToMinorUnits(maxDiscount);
    if (maximum >= BigInt(0)) discount = discount > maximum ? maximum : discount;
  }

  if (discount > subtotalMinor) discount = subtotalMinor;
  return discount < BigInt(0) ? BigInt(0) : discount;
}

function validateAndPriceOptions(
  entityName: string,
  options: ProductOption[],
  selectedOptions: Record<string, string>,
): { modifierMinor: bigint; designFiles: string[] } {
  const keys = new Set(options.map((option) => option.key));
  const unknown = Object.keys(selectedOptions).filter((key) => !keys.has(key));
  if (unknown.length) {
    throw new CheckoutResolutionError("INVALID_OPTION_KEY", 400, `${entityName}: terdapat opsi konfigurasi yang tidak dikenal.`);
  }

  let modifierMinor = BigInt(0);
  const designFiles: string[] = [];

  for (const option of options) {
    const value = selectedOptions[option.key];
    const hasValue = value !== undefined && value.trim() !== "";

    const requiredValueMissing = option.type === "checkbox"
      ? value !== "true"
      : !hasValue;
    if (option.required && requiredValueMissing) {
      throw new CheckoutResolutionError("OPTION_REQUIRED", 400, `${entityName}: ${option.name} wajib diisi.`);
    }
    if (!hasValue) continue;

    if (option.type === "select" || option.type === "radio") {
      const selected = option.values?.find((candidate) => candidate.value === value);
      if (!selected) {
        throw new CheckoutResolutionError("INVALID_OPTION", 400, `${entityName}: opsi ${option.name} tidak valid.`);
      }
      if (selected.priceModifier !== undefined) {
        modifierMinor += decimalToMinorUnits(selected.priceModifier);
      }
      continue;
    }

    if (option.type === "checkbox" && value !== "true" && value !== "false") {
      throw new CheckoutResolutionError("INVALID_OPTION", 400, `${entityName}: pilihan ${option.name} tidak valid.`);
    }

    if (option.type === "file") {
      designFiles.push(value);
      continue;
    }

    if (option.type === "number") {
      const numeric = Number(value);
      if (!Number.isFinite(numeric)) {
        throw new CheckoutResolutionError("INVALID_OPTION", 400, `${entityName}: ${option.name} harus berupa angka.`);
      }
      if (option.validation?.min !== undefined && numeric < option.validation.min) {
        throw new CheckoutResolutionError("INVALID_OPTION", 400, `${entityName}: ${option.name} minimal ${option.validation.min}.`);
      }
      if (option.validation?.max !== undefined && numeric > option.validation.max) {
        throw new CheckoutResolutionError("INVALID_OPTION", 400, `${entityName}: ${option.name} maksimal ${option.validation.max}.`);
      }
      continue;
    }

    const length = value.length;
    if (option.validation?.minLength !== undefined && length < option.validation.minLength) {
      throw new CheckoutResolutionError("INVALID_OPTION", 400, `${entityName}: ${option.name} terlalu pendek.`);
    }
    if (option.validation?.maxLength !== undefined && length > option.validation.maxLength) {
      throw new CheckoutResolutionError("INVALID_OPTION", 400, `${entityName}: ${option.name} terlalu panjang.`);
    }
    if (option.validation?.pattern) {
      let valid = false;
      try {
        valid = new RegExp(option.validation.pattern).test(value);
      } catch {
        throw new CheckoutResolutionError("INVALID_OPTION_CONFIG", 500, "Konfigurasi validasi opsi belum benar.");
      }
      if (!valid) {
        throw new CheckoutResolutionError("INVALID_OPTION", 400, `${entityName}: format ${option.name} tidak valid.`);
      }
    }
  }

  return { modifierMinor, designFiles };
}

async function resolveProductTierPrice(
  productId: string,
  quantity: number,
  basePrice: string,
  metadata: ProductAdminMetadata | null,
): Promise<bigint> {
  const normalizedTiers = await db
    .select({
      minQuantity: productPricingTiers.minQuantity,
      maxQuantity: productPricingTiers.maxQuantity,
      unitPrice: productPricingTiers.unitPrice,
    })
    .from(productPricingTiers)
    .where(and(
      eq(productPricingTiers.productId, productId),
      eq(productPricingTiers.isActive, true),
    ))
    .orderBy(desc(productPricingTiers.minQuantity));

  const normalized = normalizedTiers.find((tier) =>
    quantity >= tier.minQuantity && (tier.maxQuantity === null || tier.maxQuantity === undefined || quantity <= tier.maxQuantity),
  );
  if (normalized) return decimalToMinorUnits(normalized.unitPrice);
  // Match the public product page: legacy metadata tiers are used only when
  // the normalized pricing table has no active rows for this product.
  if (normalizedTiers.length > 0) return decimalToMinorUnits(basePrice);

  const fallbackTiers = [...(metadata?.pricing?.wholesaleTiers ?? [])]
    .filter((tier) => Number.isInteger(tier.minQuantity) && tier.minQuantity > 0)
    .sort((a, b) => b.minQuantity - a.minQuantity);
  const fallback = fallbackTiers.find((tier) =>
    quantity >= tier.minQuantity && (tier.maxQuantity === undefined || quantity <= tier.maxQuantity),
  );
  return fallback ? decimalToMinorUnits(fallback.unitPrice) : decimalToMinorUnits(basePrice);
}

export async function resolveCheckoutItems(
  items: CheckoutLineInput[],
  userId: string | null,
): Promise<ResolvedCheckoutLine[]> {
  const resolved: ResolvedCheckoutLine[] = [];

  for (const item of items) {
    if (!Number.isSafeInteger(item.quantity) || item.quantity < 1 || item.quantity > 1_000_000) {
      throw new CheckoutResolutionError("QUANTITY_ERROR", 400, "Jumlah pesanan tidak valid.");
    }

    if (item.productId) {
      const [product] = await db.select().from(products)
        .where(and(eq(products.id, item.productId), eq(products.isActive, true)))
        .limit(1);
      if (!product) {
        throw new CheckoutResolutionError("PRODUCT_NOT_FOUND", 400, "Produk tidak ditemukan atau tidak aktif.");
      }

      const minOrder = Math.max(1, product.minOrder ?? 1);
      if (item.quantity < minOrder) {
        throw new CheckoutResolutionError(
          "QUANTITY_ERROR",
          400,
          `${product.name}: minimal order ${minOrder} ${product.unit || "unit"}.`,
        );
      }

      const { modifierMinor, designFiles } = validateAndPriceOptions(
        product.name,
        (product.options || []) as ProductOption[],
        item.selectedOptions,
      );
      const baseMinor = await resolveProductTierPrice(
        product.id,
        item.quantity,
        product.basePrice,
        (product.metadata as ProductAdminMetadata | null) ?? null,
      );
      const unitPriceMinor = baseMinor + modifierMinor;
      if (unitPriceMinor < BigInt(0)) {
        throw new CheckoutResolutionError("INVALID_PRICE_CONFIGURATION", 400, "Harga konfigurasi produk tidak valid.");
      }

      resolved.push({
        productId: product.id,
        serviceId: null,
        kind: "product",
        name: product.name,
        quantity: item.quantity,
        unit: product.unit || "pcs",
        unitPrice: minorUnitsToDecimal(unitPriceMinor),
        subtotal: minorUnitsToDecimal(unitPriceMinor * BigInt(item.quantity)),
        unitPriceMinor,
        subtotalMinor: unitPriceMinor * BigInt(item.quantity),
        configuration: item.selectedOptions,
        notes: item.notes,
        designFiles,
        fulfillmentType: (product.fulfillmentType || "physical") as "physical" | "digital" | "hybrid",
      });
      continue;
    }

    if (item.serviceId) {
      const [service] = await db.select().from(services)
        .where(and(eq(services.id, item.serviceId), eq(services.isActive, true)))
        .limit(1);
      if (!service) {
        throw new CheckoutResolutionError("SERVICE_NOT_FOUND", 400, "Layanan tidak ditemukan atau tidak aktif.");
      }

      const { modifierMinor, designFiles } = validateAndPriceOptions(
        service.name,
        (service.options || []) as ProductOption[],
        item.selectedOptions,
      );
      const baseMinor = decimalToMinorUnits(service.startingPrice);
      const unitPriceMinor = baseMinor + modifierMinor;
      if (unitPriceMinor < BigInt(0)) {
        throw new CheckoutResolutionError("INVALID_PRICE_CONFIGURATION", 400, "Harga konfigurasi layanan tidak valid.");
      }

      resolved.push({
        productId: null,
        serviceId: service.id,
        kind: "service",
        name: service.name,
        quantity: item.quantity,
        unit: service.fulfillmentType === "digital" ? "paket" : "project",
        unitPrice: minorUnitsToDecimal(unitPriceMinor),
        subtotal: minorUnitsToDecimal(unitPriceMinor * BigInt(item.quantity)),
        unitPriceMinor,
        subtotalMinor: unitPriceMinor * BigInt(item.quantity),
        configuration: item.selectedOptions,
        notes: item.notes,
        designFiles,
        fulfillmentType: (service.fulfillmentType || "physical") as "physical" | "digital" | "hybrid",
      });
      continue;
    }

    throw new CheckoutResolutionError("INVALID_ITEM", 400, "Setiap item harus merujuk ke satu produk atau layanan.");
  }

  const fileReferences = [...new Set(resolved.flatMap((item) => item.designFiles))];
  if (fileReferences.length) {
    if (!userId) {
      throw new CheckoutResolutionError("AUTH_REQUIRED_FOR_UPLOAD", 401, "Silakan login untuk melampirkan file desain.");
    }

    const owned = await db.select({ url: media.url }).from(media).where(and(
      eq(media.userId, userId),
      eq(media.purpose, "customer_upload"),
      eq(media.status, "uploaded"),
      isNull(media.deletedAt),
      inArray(media.url, fileReferences),
    ));
    const allowed = new Set(owned.map((item) => item.url));
    if (fileReferences.some((url) => !allowed.has(url))) {
      throw new CheckoutResolutionError("INVALID_UPLOAD_REFERENCE", 400, "Salah satu file lampiran tidak valid atau bukan milik akun Anda.");
    }
  }

  return resolved;
}

export function sumCheckoutSubtotalMinor(items: ResolvedCheckoutLine[]): bigint {
  return items.reduce((sum, item) => sum + item.subtotalMinor, BigInt(0));
}
