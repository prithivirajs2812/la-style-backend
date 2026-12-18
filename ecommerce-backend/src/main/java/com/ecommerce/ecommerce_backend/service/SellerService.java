// src/main/java/com/ecommerce/ecommerce_backend/service/SellerService.java
package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.seller.SellerRegistrationRequest;
import com.ecommerce.ecommerce_backend.dto.seller.SellerResponse;
import com.ecommerce.ecommerce_backend.entity.Role;
import com.ecommerce.ecommerce_backend.entity.Seller;
import com.ecommerce.ecommerce_backend.entity.User;
import com.ecommerce.ecommerce_backend.exception.BadRequestException;
import com.ecommerce.ecommerce_backend.exception.ResourceNotFoundException;
import com.ecommerce.ecommerce_backend.mapper.SellerMapper;
import com.ecommerce.ecommerce_backend.repository.RoleRepository;
import com.ecommerce.ecommerce_backend.repository.SellerRepository;
import com.ecommerce.ecommerce_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SellerService {

    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SellerMapper sellerMapper;

    @Transactional
    public SellerResponse registerAsSeller(Long userId, SellerRegistrationRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (sellerRepository.findByUser_Id(userId).isPresent()) {
            throw new BadRequestException("You already have a seller profile");
        }

        if (sellerRepository.existsByGstNumber(request.getGstNumber())) {
            throw new BadRequestException("A seller account with this GST number already exists");
        }

        Seller seller = Seller.builder()
                .businessName(request.getBusinessName())
                .gstNumber(request.getGstNumber())
                .address(request.getAddress())
                .user(user)
                .verified(false)
                .build();

        Seller saved = sellerRepository.save(seller);

        Role sellerRole = roleRepository.findByName("ROLE_SELLER")
                .orElseThrow(() -> new ResourceNotFoundException("Seller role not found — has it been seeded?"));

        // Grant the role now so authorization checks (@PreAuthorize("hasRole('SELLER')"))
        // pass once the user's next access token includes it. Note: their CURRENT
        // token, already issued, won't reflect this until they log out and back in —
        // roles are baked into the JWT at login time (see JwtService.generateAccessToken).
        user.getRoles().add(sellerRole);
        userRepository.save(user);

        return sellerMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public SellerResponse getMySellerProfile(Long userId) {
        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResourceNotFoundException("You don't have a seller profile yet"));
        return sellerMapper.toResponse(seller);
    }
}