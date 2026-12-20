# Android API contract — initial catalog slice

## Base and security

- Production base URL is a deployment setting, not a credential. Android uses HTTPS only; the current Gradle default `https://madinasolution.vercel.app/` is a provisional fallback and must be confirmed by the operator before release.
- All business data continues to come from the existing Next.js backend and shared Drizzle tables. Android must never connect to PostgreSQL/Neon.
- `/api/v1/catalog` is public, read-only, cacheable for 60 seconds at the CDN with up to 5 minutes stale-while-revalidate. No authorization is required. It applies the existing shared `search` rate limit (30 requests/minute per forwarded IP; production distribution depends on configured Upstash). A `429 RATE_LIMITED` response includes `Retry-After` and rate-limit headers.
- The endpoint caps `pageSize` at 40 and search input at 100 characters. Search filters names and short descriptions. `kind` is `all`, `products`, or `services`.
- `page` and `pageSize` are positive integer offsets. For `kind=all`, pagination is applied independently to the product and service result sets; the response can contain up to `2 * pageSize` entries, and `hasMore` means at least one requested type has another page.
- Price is a display hint only. Checkout/order endpoints must re-read products, options, discounts, payment and shipping on the server.

## `GET /api/v1/catalog`

Example: `/api/v1/catalog?kind=products&q=stiker&page=1&pageSize=20`

Success `200`:

```json
{
  "success": true,
  "items": [
    {
      "id": "uuid",
      "kind": "product",
      "name": "Product name",
      "slug": "product-slug",
      "description": "Short public description",
      "imageUrl": "https://cdn.example/image.jpg",
      "price": 25000,
      "unit": "pcs",
      "minOrder": 10,
      "featured": true
    }
  ],
  "page": 1,
  "pageSize": 20,
  "hasMore": false,
  "supportWhatsApp": "6281393005035"
}
```

Service records have `kind: "service"`; `unit` and `minOrder` are `null`. `price` is `null` when the service has no configured starting price. Product price is the base catalog price, not a final configured quote.

Errors:

- `400 INVALID_KIND` — unsupported kind.
- `500 SERVER_ERROR` — generic response, without database internals.

## `GET /api/v1/catalog/{kind}/{slug}`

`kind` is exactly `product` or `service`; slug uses a bounded lowercase URL-safe format. The route only returns active records and does not expose admin metadata, customer uploads or payment information. Successful response is `{ "success": true, "type": "product", "item": { ... }, "supportWhatsApp": "628..." }`. The item contains the public description, gallery references, display price, product specifications/options/production estimate or service features/deliverables/process steps/estimate, as applicable. Missing optional database JSON fields may be null. `404 NOT_FOUND`, `429 RATE_LIMITED` and generic `500 SERVER_ERROR` use the same response conventions as the list route. CDN cache is 60 seconds with 5-minute stale-while-revalidate.

## Existing endpoints audited but not yet mobile contracts

Existing routes are currently website contracts, not guaranteed stable public mobile APIs. They use the `madina_session` HttpOnly cookie and should not be called from the app as a bearer-token API.

| Capability | Existing route(s) | Mobile status |
|---|---|---|
| Sign in/register/session | `/api/auth/login`, `/api/auth/register`, `/api/auth/me`, `/api/auth/logout` | Blocked pending dedicated mobile authentication/token contract. |
| Search | `/api/search?q=...` | Existing unversioned read endpoint; `/api/v1/catalog?q=...` is the initial app path. |
| Cart checks | `/api/cart/validate`, `/api/cart/coupon` | Website route behavior; not used by Android currently. |
| Create order | `POST /api/orders` | Server recalculates item values; mobile needs auth/guest abuse policy, idempotency key contract and tested delivery/payment contract. |
| Account orders | `/api/account/orders`, `/api/account/orders/[id]` | Cookie-authenticated; blocked pending mobile auth. |
| Payment | `/api/orders/[id]/payment`, `/api/payments/*` | Provider-backed server operations; Android integration not enabled. |
| Customer data | `/api/account/profile`, `/api/account/addresses`, `/api/account/favorites` | Cookie-authenticated; blocked pending mobile auth. |
| Notification inbox | `/api/notifications/*` | Cookie-authenticated; no FCM registration/consent contract verified. |

## Required contracts before commerce launch

- `/api/v1/auth/*`: access/refresh token lifecycle, refresh rotation, revocation, device sessions, error schema, OAuth PKCE and email-verification rules.
- `/api/v1/checkout/quote`: server-side price/tax/shipping/discount quote with expiry; `POST /api/v1/orders` with idempotency key and server validation.
- `/api/v1/orders*`: ownership-filtered order status/history, payment provider action, invoices and shipment details.
- `/api/v1/quotations`: schema, upload ownership, size/MIME policy, malware scanning, idempotency and tracking status.
- `/api/v1/customers/*`, `/api/v1/notifications/*`: authorization policy, pagination and deletion behavior.
- OpenAPI schema and compatibility/versioning checks for each new endpoint.

Do not treat the planned routes above as implemented until the backend exposes and tests them.
