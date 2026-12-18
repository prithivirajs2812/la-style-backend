package com.ecommerce.ecommerce_backend.config;

import com.ecommerce.ecommerce_backend.Enum.BannerEffect;
import com.ecommerce.ecommerce_backend.Enum.BannerTheme;
import com.ecommerce.ecommerce_backend.entity.*;
import com.ecommerce.ecommerce_backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Fills an EMPTY database with demo data: demo accounts, categories, ~30 products with variants and
 * images, reviews, coupons and home banners. Runs ONLY when the "demo" profile is active:
 *
 *   DB_PASSWORD=... JWT_SECRET=... ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev,demo
 *
 * It does nothing if any product already exists, so it is safe to leave switched on.
 * Never enable it in production. Image URLs are placeholders (picsum.photos); replace them from
 * the seller/admin screens or edit IMG below.
 */
@Slf4j
@Component
@Profile("demo")
@Order(2) // after DataSeeder (roles)
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final SellerRepository sellerRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final CouponRepository couponRepository;
    private final HomeBannerRepository homeBannerRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.demo-password:Demo@12345}")
    private String demoPassword;

    private static String img(String seed, int w, int h) {
        return "https://picsum.photos/seed/" + seed + "/" + w + "/" + h;
    }

    // name, image seed
    private static final String[][] CATEGORIES = {
            {"Dresses", "dresses"}, {"Tops", "tops"}, {"Denim", "denim"},
            {"Outerwear", "outerwear"}, {"Footwear", "footwear"}, {"Accessories", "accessories"}
    };

    // category, title, description, price, discount% (0 = none), sizes (csv or ""), colours (csv or "")
    private static final String[][] PRODUCTS = {
            {"Dresses", "Satin Slip Midi Dress", "Fluid satin midi with a cowl neck and adjustable straps.", "3499", "20", "XS,S,M,L", "Plum,Black"},
            {"Dresses", "Linen Wrap Dress", "Breathable linen blend wrap dress for warm days.", "2799", "0", "S,M,L", "Sand,Sage"},
            {"Dresses", "Velvet Evening Gown", "Floor-length velvet gown with a low back.", "6999", "15", "S,M,L", "Midnight,Wine"},
            {"Dresses", "Floral Tea Dress", "Light cotton tea dress with a soft floral print.", "2299", "10", "XS,S,M,L,XL", "Ivory"},
            {"Dresses", "Pleated Shirt Dress", "Belted shirt dress with a crisp pleated skirt.", "3199", "0", "S,M,L", "Navy,Olive"},
            {"Tops", "Ribbed Knit Tank", "Stretch rib knit tank, an everyday layer.", "799", "0", "XS,S,M,L", "White,Black,Plum"},
            {"Tops", "Oversized Poplin Shirt", "Relaxed cotton poplin shirt with a dropped shoulder.", "1599", "25", "S,M,L,XL", "White,Sky"},
            {"Tops", "Silk Blend Blouse", "Sheen silk-blend blouse with pearl buttons.", "2499", "0", "S,M,L", "Champagne,Black"},
            {"Tops", "Cropped Cardigan", "Soft merino-blend cropped cardigan.", "1899", "10", "S,M,L", "Cream,Lilac"},
            {"Tops", "Graphic Boxy Tee", "Heavyweight boxy tee with a small gold embroidery.", "999", "0", "S,M,L,XL", "Black,White"},
            {"Denim", "High-Rise Straight Jeans", "Classic straight leg, high rise, rigid denim.", "2599", "0", "26,28,30,32", "Indigo,Washed"},
            {"Denim", "Wide-Leg Jeans", "Relaxed wide-leg with a clean hem.", "2899", "15", "26,28,30,32", "Mid Blue"},
            {"Denim", "Denim Trucker Jacket", "Structured trucker jacket with brass buttons.", "3299", "0", "S,M,L", "Indigo,Black"},
            {"Denim", "Denim Midi Skirt", "Front-slit midi skirt in stretch denim.", "1999", "20", "S,M,L", "Light Wash"},
            {"Outerwear", "Wool Blend Overcoat", "Tailored longline overcoat in a warm wool blend.", "8999", "20", "S,M,L", "Camel,Charcoal"},
            {"Outerwear", "Quilted Puffer Jacket", "Lightweight quilted puffer with a stand collar.", "4599", "0", "S,M,L,XL", "Black,Plum"},
            {"Outerwear", "Faux Leather Biker", "Cropped biker jacket in soft faux leather.", "5299", "10", "S,M,L", "Black"},
            {"Outerwear", "Belted Trench Coat", "Water-resistant trench with a storm flap.", "6499", "0", "S,M,L", "Stone"},
            {"Footwear", "Leather Ankle Boots", "Block-heel ankle boots in smooth leather.", "5499", "15", "36,37,38,39,40", "Black,Tan"},
            {"Footwear", "Minimal White Sneakers", "Clean leather sneakers with a cushioned sole.", "3999", "0", "36,37,38,39,40,41", "White"},
            {"Footwear", "Strappy Heeled Sandals", "Metallic strappy sandals, 7 cm heel.", "3299", "25", "36,37,38,39", "Gold,Silver"},
            {"Footwear", "Suede Loafers", "Soft suede loafers with a gold bit.", "3799", "0", "36,37,38,39,40", "Taupe,Black"},
            {"Accessories", "Gold Hoop Earrings", "18k gold-plated chunky hoops.", "1299", "0", "", "Gold"},
            {"Accessories", "Pearl Drop Necklace", "Freshwater pearl drop on a fine gold chain.", "1899", "10", "", "Pearl"},
            {"Accessories", "Leather Tote Bag", "Structured tote with an interior zip pocket.", "4999", "20", "", "Black,Tan,Plum"},
            {"Accessories", "Silk Scarf", "Hand-rolled silk twill scarf with a gold border.", "1499", "0", "", "Plum,Ivory"},
            {"Accessories", "Mini Crossbody Bag", "Compact crossbody with a chain strap.", "2799", "15", "", "Black,Gold"},
            {"Accessories", "Wool Beanie", "Ribbed merino beanie.", "699", "0", "", "Charcoal,Cream"},
            {"Accessories", "Leather Belt", "Full-grain belt with a brushed gold buckle.", "1199", "0", "S,M,L", "Black,Brown"},
            {"Accessories", "Cat-Eye Sunglasses", "UV400 cat-eye frames with a gold temple.", "1799", "30", "", "Black,Tortoise"}
    };

    private static final String[] COMMENTS = {
            "Fits true to size and the fabric feels premium.", "Lovely colour, exactly like the photos.",
            "Good quality for the price. Delivery was quick.", "Stitching is neat, very happy with it.",
            "Nice, but runs slightly small. Size up.", "Looks elegant, got a lot of compliments.",
            "Comfortable all day. Would buy again.", "A bit pricey but worth it."
    };

    @Override
    @Transactional
    public void run(String... args) {
        if (productRepository.count() > 0) {
            log.info("Demo seed skipped: products already exist.");
            return;
        }
        log.warn("Seeding DEMO data. Do not use the demo profile in production.");

        Role userRole = role("ROLE_USER");
        Role sellerRole = role("ROLE_SELLER");
        Role adminRole = role("ROLE_ADMIN");

        user("Demo", "Admin", "admin@lastyle.demo", Set.of(adminRole, userRole));
        User sellerUser = user("Demo", "Seller", "seller@lastyle.demo", Set.of(sellerRole, userRole));
        List<User> customers = new ArrayList<>();
        String[] names = {"Asha", "Ravi", "Meera", "Karan", "Divya"};
        for (int i = 0; i < names.length; i++) {
            customers.add(user(names[i], "Customer", "customer" + (i + 1) + "@lastyle.demo", Set.of(userRole)));
        }

        Seller seller = sellerRepository.save(Seller.builder()
                .businessName("LA Style Boutique")
                .gstNumber("DEMO00000000001")
                .address("12 Fashion Street, Chennai")
                .verified(true)
                .user(sellerUser)
                .build());

        Map<String, Category> cats = new HashMap<>();
        for (String[] c : CATEGORIES) {
            cats.put(c[0], categoryRepository.save(Category.builder()
                    .name(c[0]).image(img("cat-" + c[1], 600, 600)).build()));
        }

        Random rnd = new Random(42); // fixed seed: same demo data every time
        int n = 0;
        for (String[] p : PRODUCTS) {
            n++;
            String slug = "p" + n;
            Product product = Product.builder()
                    .title(p[1]).description(p[2])
                    .price(new BigDecimal(p[3]))
                    .discountPercent(new BigDecimal(p[4]))
                    .image(img(slug + "-a", 800, 1000))
                    .images(new ArrayList<>(List.of(
                            img(slug + "-a", 800, 1000), img(slug + "-b", 800, 1000), img(slug + "-c", 800, 1000))))
                    .seller(seller).category(cats.get(p[0]))
                    .stock(0)
                    .build();

            String[] sizes = p[5].isBlank() ? new String[]{""} : p[5].split(",");
            String[] colours = p[6].isBlank() ? new String[]{""} : p[6].split(",");
            int total = 0;
            int v = 0;
            for (String size : sizes) {
                for (String colour : colours) {
                    v++;
                    int stock = 3 + rnd.nextInt(15);
                    total += stock;
                    product.getVariants().add(ProductVariant.builder()
                            .product(product)
                            .size(size.isBlank() ? null : size)
                            .color(colour.isBlank() ? null : colour)
                            .sku("DEMO-" + String.format("%03d", n) + "-" + String.format("%02d", v))
                            .stock(stock).active(true).build());
                }
            }
            product.setStock(total); // product stock = sum of variant stock (see Product.java)
            product = productRepository.save(product);

            // 0-4 reviews, one per customer (unique per product + user)
            int reviews = rnd.nextInt(5);
            List<User> pool = new ArrayList<>(customers);
            Collections.shuffle(pool, rnd);
            for (int r = 0; r < reviews; r++) {
                reviewRepository.save(Review.builder()
                        .product(product).user(pool.get(r))
                        .rating(3 + rnd.nextInt(3)) // 3..5
                        .comment(COMMENTS[rnd.nextInt(COMMENTS.length)]).build());
            }
        }

        coupon("WELCOME10", "10", 365);
        coupon("LUXE20", "20", 90);
        coupon("FESTIVE15", "15", 30);

        Long dresses = cats.get("Dresses").getId();
        Long outer = cats.get("Outerwear").getId();
        Instant now = Instant.now();
        banner("The Winter Edit", "Coats, knits and boots in plum and gold.", "NEW SEASON", "Shop outerwear",
                "/shop?categoryId=" + outer, BannerTheme.MIDNIGHT, BannerEffect.SPARKLES, 1, null, "banner-winter");
        banner("Evening, Elevated", "Satin and velvet dresses for every occasion.", "UP TO 20% OFF", "Shop dresses",
                "/shop?categoryId=" + dresses, BannerTheme.BERRY, BannerEffect.CONFETTI, 2,
                now.plus(7, ChronoUnit.DAYS), "banner-evening");
        banner("Gold Hour Accessories", "Hoops, pearls and totes to finish the look.", "FROM Rs 699", "Shop accessories",
                "/shop?categoryId=" + cats.get("Accessories").getId(), BannerTheme.GOLD, BannerEffect.SPARKLES, 3,
                null, "banner-gold");

        log.warn("Demo data ready. Logins (password '{}'): admin@lastyle.demo, seller@lastyle.demo, "
                + "customer1@lastyle.demo ... customer5@lastyle.demo. Coupons: WELCOME10, LUXE20, FESTIVE15.", demoPassword);
    }

    private Role role(String name) {
        return roleRepository.findByName(name).orElseGet(() -> roleRepository.save(Role.builder().name(name).build()));
    }

    private User user(String first, String last, String email, Set<Role> roles) {
        return userRepository.findByEmail(email).orElseGet(() -> userRepository.save(User.builder()
                .firstName(first).lastName(last).email(email)
                .password(passwordEncoder.encode(demoPassword))
                .enabled(true).roles(new HashSet<>(roles)).build()));
    }

    private void coupon(String code, String pct, int days) {
        couponRepository.save(Coupon.builder().code(code).discountPercent(new BigDecimal(pct))
                .expiryDate(LocalDateTime.now().plusDays(days)).active(true).build());
    }

    private void banner(String title, String subtitle, String badge, String cta, String link,
                        BannerTheme theme, BannerEffect effect, int order, Instant endsAt, String imgSeed) {
        homeBannerRepository.save(HomeBanner.builder()
                .title(title).subtitle(subtitle).badgeText(badge).ctaText(cta).ctaLink(link)
                .imageUrl(img(imgSeed, 1600, 800)).theme(theme).effect(effect)
                .displayOrder(order).endsAt(endsAt).active(true).build());
    }
}
