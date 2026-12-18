package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.product.PriceRangeResponse;
import com.ecommerce.ecommerce_backend.dto.product.ProductCreateRequest;
import com.ecommerce.ecommerce_backend.dto.product.ProductFilterRequest;
import com.ecommerce.ecommerce_backend.dto.product.ProductResponse;
import com.ecommerce.ecommerce_backend.dto.product.ProductSuggestionResponse;
import com.ecommerce.ecommerce_backend.dto.product.ProductVariantRequest;
import com.ecommerce.ecommerce_backend.dto.product.ProductUpdateRequest;
import com.ecommerce.ecommerce_backend.entity.Category;
import com.ecommerce.ecommerce_backend.entity.Product;
import com.ecommerce.ecommerce_backend.entity.ProductVariant;
import com.ecommerce.ecommerce_backend.entity.Seller;
import com.ecommerce.ecommerce_backend.exception.BadRequestException;
import com.ecommerce.ecommerce_backend.exception.ConflictException;
import com.ecommerce.ecommerce_backend.exception.ForbiddenException;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.mapper.ProductMapper;
import com.ecommerce.ecommerce_backend.repository.ReviewRepository;
import com.ecommerce.ecommerce_backend.repository.projection.ProductRatingStat;
import com.ecommerce.ecommerce_backend.repository.CategoryRepository;
import com.ecommerce.ecommerce_backend.repository.OrderItemRepository;
import com.ecommerce.ecommerce_backend.repository.ProductRepository;
import com.ecommerce.ecommerce_backend.repository.ProductVariantRepository;
import com.ecommerce.ecommerce_backend.repository.SellerRepository;
import com.ecommerce.ecommerce_backend.repository.projection.ProductPerformance;
import com.ecommerce.ecommerce_backend.repository.spec.ProductSpecifications;
import com.ecommerce.ecommerce_backend.repository.spec.ProductSpecifications.SortOption;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final SellerRepository sellerRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductMapper productMapper;
    private final ProductVariantRepository productVariantRepository;
    private final ReviewRepository reviewRepository;

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = findProductOrThrow(id);
        return toResponseWithRating(product);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        return toResponsePage(productRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getProductsByCategory(Long categoryId, Pageable pageable) {
        return toResponsePage(productRepository.findByCategory_Id(categoryId, pageable));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(String keyword, Pageable pageable) {
        return toResponsePage(productRepository.findByTitleContainingIgnoreCase(keyword, pageable));
    }

    private static final int MAX_PAGE_SIZE = 48;

    /** One entry point for the shop and search pages: keyword + filters + sort, all optional. */
    @Transactional(readOnly = true)
    public Page<ProductResponse> filterProducts(ProductFilterRequest f) {
        int size = Math.min(Math.max(f.getSize(), 1), MAX_PAGE_SIZE);
        int page = Math.max(f.getPage(), 0);

        Specification<Product> spec = Specification.allOf(
                ProductSpecifications.matchesKeyword(f.getQ()),
                ProductSpecifications.inCategory(f.getCategoryId()),
                ProductSpecifications.effectivePriceBetween(f.getMinPrice(), f.getMaxPrice()),
                ProductSpecifications.ratingAtLeast(f.getMinRating()),
                ProductSpecifications.inStockOnly(f.isInStock()),
                ProductSpecifications.onSaleOnly(f.isOnSale()),
                ProductSpecifications.orderedBy(SortOption.from(f.getSortBy()))
        );

        // Unsorted on purpose: ordering is applied by the spec (see orderedBy).
        return toResponsePage(productRepository.findAll(spec, PageRequest.of(page, size)));
    }

    /** Lightweight autocomplete for the navbar search box. */
    @Transactional(readOnly = true)
    public List<ProductSuggestionResponse> suggest(String q, int limit) {
        if (q == null || q.trim().length() < 2) {
            return List.of();
        }
        Specification<Product> spec = Specification.allOf(
                ProductSpecifications.matchesKeyword(q),
                ProductSpecifications.orderedBy(SortOption.NEWEST)
        );
        return productRepository.findAll(spec, PageRequest.of(0, Math.min(Math.max(limit, 1), 10)))
                .map(p -> new ProductSuggestionResponse(p.getId(), p.getTitle(), p.getImage()))
                .getContent();
    }

    @Transactional(readOnly = true)
    public PriceRangeResponse getPriceRange() {
        PriceRangeResponse range = productRepository.findPriceRange();
        if (range == null || range.getMin() == null || range.getMax() == null) {
            return new PriceRangeResponse(java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO);
        }
        return range;
    }

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request, Long userId) {
        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ForbiddenException("Only registered sellers can create products"));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        Product product = productMapper.toEntity(request);
        product.setCategory(category);
        product.setSeller(seller);

        List<String> images = request.getImages() != null ? new ArrayList<>(request.getImages()) : new ArrayList<>();
        product.setImages(images);
        // A blank cover with a populated gallery is exactly what breaks product
        // cards/cart/wishlist (they all read the cover field directly) — so if the
        // seller only filled in gallery images, promote the first one to cover.
        if ((product.getImage() == null || product.getImage().isBlank()) && !images.isEmpty()) {
            product.setImage(images.get(0));
        }

        applyVariants(product, request.getVariants());

        Product saved = productRepository.save(product);
        return toResponseWithRating(saved);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductUpdateRequest request, Long userId, boolean isAdmin) {
        Product product = findProductOrThrow(id);

        if (!isAdmin && !product.getSeller().getUser().getId().equals(userId)) {
            throw new ForbiddenException("You do not have permission to update this product");
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));

        productMapper.updateEntityFromRequest(request, product);
        product.setCategory(category);
        if (request.getImages() != null) {
            product.setImages(new ArrayList<>(request.getImages()));
        }
        if ((product.getImage() == null || product.getImage().isBlank())
                && product.getImages() != null && !product.getImages().isEmpty()) {
            product.setImage(product.getImages().get(0));
        }

        applyVariants(product, request.getVariants());

        Product saved = productRepository.save(product);
        return toResponseWithRating(saved);
    }

    private static String clean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * Syncs the product's size/colour variants with what the seller submitted.
     *
     *  - null list            -> leave existing variants untouched
     *  - entries with an id   -> update that variant
     *  - entries without id   -> create a new variant
     *  - existing, not listed -> retired (active=false), never deleted: orders reference them
     *
     * While at least one variant is active, product.stock is forced to the sum of their stock so
     * every stock-based feature (listing, filters, deals, dashboards) stays consistent.
     */
    private void applyVariants(Product product, List<ProductVariantRequest> requests) {
        if (requests == null) {
            return;
        }

        // ---- validate everything before touching any entity ----
        Set<String> seenCombos = new HashSet<>();
        Set<String> seenSkus = new HashSet<>();
        for (ProductVariantRequest req : requests) {
            String size = clean(req.getSize());
            String color = clean(req.getColor());
            String sku = clean(req.getSku());

            if (size == null && color == null) {
                throw new BadRequestException("Each variant needs a size or a color");
            }

            String combo = (size == null ? "" : size.toLowerCase()) + "|" + (color == null ? "" : color.toLowerCase());
            if (!seenCombos.add(combo)) {
                throw new BadRequestException("Duplicate variant: "
                        + (size != null && color != null ? size + " / " + color : (size != null ? size : color)));
            }

            if (sku != null) {
                if (!seenSkus.add(sku.toLowerCase())) {
                    throw new BadRequestException("Duplicate SKU in request: " + sku);
                }
                productVariantRepository.findBySku(sku)
                        .filter(found -> req.getId() == null || !found.getId().equals(req.getId()))
                        .ifPresent(found -> {
                            throw new ConflictException("SKU \"" + sku + "\" is already used by another variant");
                        });
            }
        }

        Map<Long, ProductVariant> existingById = new HashMap<>();
        for (ProductVariant v : product.getVariants()) {
            if (v.getId() != null) {
                existingById.put(v.getId(), v);
            }
        }

        // ---- apply ----
        Set<Long> keptIds = new HashSet<>();
        for (ProductVariantRequest req : requests) {
            ProductVariant variant;
            if (req.getId() != null) {
                variant = existingById.get(req.getId());
                if (variant == null) {
                    throw new BadRequestException("Variant " + req.getId() + " does not belong to this product");
                }
                keptIds.add(variant.getId());
            } else {
                variant = ProductVariant.builder().product(product).build();
                product.getVariants().add(variant);
            }
            variant.setSize(clean(req.getSize()));
            variant.setColor(clean(req.getColor()));
            variant.setSku(clean(req.getSku()));
            variant.setStock(req.getStock());
            variant.setActive(true);
        }

        for (ProductVariant variant : product.getVariants()) {
            if (variant.getId() != null && !keptIds.contains(variant.getId()) && variant.isActive()) {
                variant.setActive(false);
                variant.setStock(0);
                variant.setSku(null); // free the SKU for reuse
            }
        }

        if (product.hasActiveVariants()) {
            int total = product.getVariants().stream()
                    .filter(ProductVariant::isActive)
                    .mapToInt(ProductVariant::getStock)
                    .sum();
            product.setStock(total);
        }
    }

    @Transactional
    public void deleteProduct(Long id, Long userId, boolean isAdmin) {
        Product product = findProductOrThrow(id);

        // The controller's @PreAuthorize already allows ROLE_ADMIN or the owning seller —
        // this check needs to mirror that, otherwise an admin passes the controller guard
        // but still gets rejected here.
        if (!isAdmin && !product.getSeller().getUser().getId().equals(userId)) {
            throw new ForbiddenException("You do not have permission to delete this product");
        }

        productRepository.delete(product);
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    // ProductService.java — add this method
    @Transactional(readOnly = true)
    public Page<ProductResponse> getMyProducts(Long userId, Pageable pageable) {
        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ForbiddenException("Only registered sellers can view their products"));
        return toResponsePage(productRepository.findBySeller_Id(seller.getId(), pageable));
    }

    // ProductService.java — add this
    @Transactional(readOnly = true)
    public Page<ProductResponse> getDeals(Pageable pageable) {
        return toResponsePage(productRepository.findDeals(pageable));
    }

    // Site-wide bestsellers by units sold, for the home page's "Trending Now" section.
    @Transactional(readOnly = true)
    public List<ProductResponse> getTrendingProducts(int limit) {
        List<ProductPerformance> topSellers =
                orderItemRepository.getTopSellingProducts(PageRequest.of(0, limit));

        List<Long> orderedIds = topSellers.stream()
                .map(ProductPerformance::getProductId)
                .toList();

        if (orderedIds.isEmpty()) {
            return List.of();
        }

        Map<Long, Product> byId = new LinkedHashMap<>();
        productRepository.findAllById(orderedIds).forEach(p -> byId.put(p.getId(), p));

        List<ProductResponse> responses = orderedIds.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .map(productMapper::toResponse)
                .toList();
        attachRatings(responses);
        return responses;
    }

    // ---- ratings -------------------------------------------------------------------------

    private Page<ProductResponse> toResponsePage(Page<Product> page) {
        Page<ProductResponse> mapped = page.map(productMapper::toResponse);
        attachRatings(mapped.getContent());
        return mapped;
    }

    private ProductResponse toResponseWithRating(Product product) {
        ProductResponse response = productMapper.toResponse(product);
        attachRatings(List.of(response));
        return response;
    }

    /** Adds averageRating / reviewCount to already-mapped products using a single grouped query. */
    private void attachRatings(List<ProductResponse> responses) {
        if (responses.isEmpty()) {
            return;
        }
        List<Long> ids = responses.stream().map(ProductResponse::getId).toList();
        Map<Long, ProductRatingStat> stats = new HashMap<>();
        reviewRepository.findRatingStatsByProductIds(ids).forEach(s -> stats.put(s.getProductId(), s));

        for (ProductResponse response : responses) {
            ProductRatingStat stat = stats.get(response.getId());
            if (stat == null || stat.getReviewCount() == null || stat.getReviewCount() == 0) {
                response.setAverageRating(null);
                response.setReviewCount(0L);
            } else {
                response.setAverageRating(Math.round(stat.getAverageRating() * 10.0) / 10.0);
                response.setReviewCount(stat.getReviewCount());
            }
        }
    }
}
