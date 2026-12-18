# Demo data

Fills an EMPTY database with 6 categories, 30 products (with size/colour variants and 3 images each),
reviews, 3 coupons, 3 home banners and demo accounts. Skips itself if any product exists.

Run (needs DB_PASSWORD and JWT_SECRET, see SECRETS.md):

    ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev,demo

Logins, password `Demo@12345` (change with app.seed.demo-password):
- admin@lastyle.demo   (admin)
- seller@lastyle.demo  (verified seller, owns all products)
- customer1@lastyle.demo ... customer5@lastyle.demo

Coupons: WELCOME10 (10%), LUXE20 (20%), FESTIVE15 (15%).
Images are placeholders from picsum.photos; replace them from the seller/admin screens.
Never use the demo profile in production.
