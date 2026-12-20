# Android UI/UX — catalog experience

## Interaction and visual decisions

- Uses the existing website icon and brand tokens (Madina orange, warm canvas and dark ink) rather than inventing a new mark. The orange hero uses a restrained tonal gradient and one clear browse action.
- Material 3 app bar includes the recognizable brand mark and a persistent support action. Search has a keyboard search action, debounce in the ViewModel, and a clear affordance. Type filters sit in a horizontally scrollable chip row for narrow screens.
- Catalog content remains the same active product/service records exposed by the shared backend. Featured items get a subtle label, prices are formatted for Indonesia, and a clear “load more” action uses the server's bounded pagination. The CTA calls support; it does not simulate add-to-cart or checkout.
- Cards are one large touch target with merged accessibility semantics. Image alternatives use catalog names; empty/error/retry/loading have distinct presentations. Loading skeletons reduce perceived waiting and layout jumps.
- Detail uses an accessible scrollable modal sheet with a horizontal photo gallery, price/minimum quantity and time estimates, product specifications, service deliverables, and configured options. The bottom support action stays visible while the detail content scrolls and opens WhatsApp with the item name prefilled.
- A system light/dark theme follows the device setting. Content width is capped to 720 dp and centered on wider screens. Search keyboard is dismissed on Search; the detail sheet responds to the IME. The hero scroll action respects Android's animator-disabled/reduced-motion setting.
- Color contrast is handled through Material 3 surface/on-surface tokens for regular surfaces; the hero uses white text on the brand fill. Touch actions use Material buttons/chips and icon buttons. System font scaling remains native Compose behavior.

## Not yet implemented / release gates

- UX is currently Indonesian-only. English locale, localization testing and RTL validation are not included.
- No product-option selection form, cart, favorites, account, quotation, payment or order progress should be implied by this browse-only UI.
- Browse caching/offline modes are not present yet; errors offer retry and support fallback.
- Compose accessibility scanner, TalkBack traversal, large-font/device screenshots, tablet/landscape and performance checks require Android runner/device execution. No visual or accessibility test is claimed as passed.
- Verify final colors and copy against current production branding and business terminology before store screenshots.
