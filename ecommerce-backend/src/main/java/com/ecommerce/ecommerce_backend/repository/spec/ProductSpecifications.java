package com.ecommerce.ecommerce_backend.repository.spec;

import com.ecommerce.ecommerce_backend.entity.Product;
import com.ecommerce.ecommerce_backend.entity.Review;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Composable filters for the storefront product listing.
 *
 * Every method returns a Specification that is a no-op (null predicate) when its
 * input is empty, so callers can chain them freely with Specification.allOf(...).
 */
public final class ProductSpecifications {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private ProductSpecifications() {}

    public enum SortOption {
        NEWEST, PRICE_ASC, PRICE_DESC, DISCOUNT, RATING;

        public static SortOption from(String raw) {
            if (raw == null) return NEWEST;
            return switch (raw.trim().toLowerCase()) {
                case "price_asc" -> PRICE_ASC;
                case "price_desc" -> PRICE_DESC;
                case "discount" -> DISCOUNT;
                case "rating" -> RATING;
                default -> NEWEST;
            };
        }
    }

    /** Every whitespace-separated term must appear in the title, description or category name. */
    public static Specification<Product> matchesKeyword(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) return null;

            Join<Object, Object> category = root.join("category", JoinType.LEFT);
            List<Predicate> perTerm = new ArrayList<>();
            for (String term : keyword.trim().toLowerCase().split("\\s+")) {
                String pattern = "%" + escapeLike(term) + "%";
                perTerm.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("description")), pattern, '\\'),
                        cb.like(cb.lower(category.<String>get("name")), pattern, '\\')
                ));
            }
            return cb.and(perTerm.toArray(new Predicate[0]));
        };
    }

    public static Specification<Product> inCategory(Long categoryId) {
        return (root, query, cb) ->
                categoryId == null ? null : cb.equal(root.get("category").get("id"), categoryId);
    }

    /**
     * Filters on the price the customer actually pays (after discount). Compared as
     * price * (100 - discount) against bound * 100, which avoids a SQL division.
     */
    public static Specification<Product> effectivePriceBetween(BigDecimal min, BigDecimal max) {
        return (root, query, cb) -> {
            if (min == null && max == null) return null;
            Expression<BigDecimal> scaled = effectivePriceTimes100(root, cb);
            List<Predicate> preds = new ArrayList<>();
            if (min != null) preds.add(cb.greaterThanOrEqualTo(scaled, min.multiply(HUNDRED)));
            if (max != null) preds.add(cb.lessThanOrEqualTo(scaled, max.multiply(HUNDRED)));
            return cb.and(preds.toArray(new Predicate[0]));
        };
    }

    public static Specification<Product> inStockOnly(boolean inStock) {
        return (root, query, cb) -> inStock ? cb.greaterThan(root.<Integer>get("stock"), 0) : null;
    }

    public static Specification<Product> onSaleOnly(boolean onSale) {
        return (root, query, cb) -> onSale
                ? cb.greaterThan(root.<BigDecimal>get("discountPercent"), BigDecimal.ZERO)
                : null;
    }

    /** Average review rating >= minRating. Unreviewed products are excluded when this is set. */
    public static Specification<Product> ratingAtLeast(Double minRating) {
        return (root, query, cb) -> {
            if (minRating == null || minRating <= 0 || query == null) return null;
            return cb.greaterThanOrEqualTo(avgRating(root, query, cb), minRating);
        };
    }

    /**
     * Applies ordering inside the Specification, because price-after-discount and
     * average rating are computed values that Pageable's property-based Sort cannot express.
     * Callers must pass an UNSORTED Pageable, otherwise Spring Data replaces this ordering.
     */
    public static Specification<Product> orderedBy(SortOption sort) {
        return (root, query, cb) -> {
            if (query == null) return null;
            // The count query also runs the spec; ordering there is invalid.
            Class<?> type = query.getResultType();
            if (Long.class.equals(type) || long.class.equals(type)) return null;

            List<Order> orders = new ArrayList<>();
            switch (sort) {
                case PRICE_ASC -> orders.add(cb.asc(effectivePriceTimes100(root, cb)));
                case PRICE_DESC -> orders.add(cb.desc(effectivePriceTimes100(root, cb)));
                case DISCOUNT -> orders.add(cb.desc(
                        cb.coalesce(root.<BigDecimal>get("discountPercent"), BigDecimal.ZERO)));
                case RATING -> orders.add(cb.desc(cb.coalesce(avgRating(root, query, cb), 0.0)));
                case NEWEST -> { /* handled by the tie-breakers below */ }
            }
            orders.add(cb.desc(root.get("createdAt")));
            orders.add(cb.desc(root.get("id")));
            query.orderBy(orders);
            return null;
        };
    }

    // ---- helpers -------------------------------------------------------------

    /** price * (100 - COALESCE(discountPercent, 0)) — i.e. the effective price in hundredths. */
    private static Expression<BigDecimal> effectivePriceTimes100(Root<Product> root, CriteriaBuilder cb) {
        Expression<BigDecimal> price = root.get("price");
        Expression<BigDecimal> discount = cb.coalesce(root.<BigDecimal>get("discountPercent"), BigDecimal.ZERO);
        Expression<BigDecimal> remaining = cb.diff(HUNDRED, discount);
        return cb.prod(price, remaining);
    }

    private static Expression<Double> avgRating(Root<Product> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Subquery<Double> sub = query.subquery(Double.class);
        Root<Review> review = sub.from(Review.class);
        sub.select(cb.avg(review.<Integer>get("rating")))
           .where(cb.equal(review.get("product"), root));
        return sub;
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
