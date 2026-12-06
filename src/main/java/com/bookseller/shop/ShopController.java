package com.bookseller.shop;

import com.bookseller.user.Role;
import com.bookseller.user.User;
import com.bookseller.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/shops")
public class ShopController {
    private final ShopRepository shops;
    private final UserRepository users;

    public ShopController(ShopRepository shops, UserRepository users) {
        this.shops = shops;
        this.users = users;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShopResponse create(@AuthenticationPrincipal User user, @Valid @RequestBody ShopRequest request) {
        if (user.getRole() != Role.SELLER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only sellers can create shops");
        }
        String slug = slugify(request.name());
        if (shops.existsBySlug(slug)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A shop with this name already exists");
        }
        return ShopResponse.from(shops.save(new Shop(request.name().trim(), slug, request.description(),
                request.contactEmail(), request.contactPhone(), request.address(), user)));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('SELLER')")
    public List<ShopResponse> mine(@AuthenticationPrincipal User user) {
        return shops.findAllByOwnerId(user.getId()).stream().map(ShopResponse::from).toList();
    }

    @GetMapping("/{slug}")
    public ShopResponse getBySlug(@PathVariable String slug) {
        Shop shop = shops.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shop not found"));
        if (shop.getStatus() != ShopStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Shop not found");
        }
        return ShopResponse.from(shop);
    }

    @PutMapping("/{id}")
    public ShopResponse update(@PathVariable UUID id, @AuthenticationPrincipal User user,
                               @Valid @RequestBody UpdateShopRequest request) {
        Shop shop = shops.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shop not found"));
        if (user.getRole() != Role.ADMIN && !shop.getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot update this shop");
        }
        shop.updateDetails(request.name().trim(), request.description(), request.contactEmail(),
                request.contactPhone(), request.address());
        return ShopResponse.from(shops.save(shop));
    }

    private static String slugify(String value) {
        return value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }

    public record ShopRequest(@NotBlank @Size(max = 120) String name,
                              @Size(max = 2000) String description,
                              @Email @Size(max = 254) String contactEmail,
                              @Size(max = 32) String contactPhone,
                              @Size(max = 500) String address) {}

    public record UpdateShopRequest(@NotBlank @Size(max = 120) String name,
                                    @Size(max = 2000) String description,
                                    @Email @Size(max = 254) String contactEmail,
                                    @Size(max = 32) String contactPhone,
                                    @Size(max = 500) String address) {}

    public record ShopResponse(UUID id, String name, String slug, String description,
                               String contactEmail, String contactPhone, String address,
                               UUID ownerId, ShopStatus status) {
        static ShopResponse from(Shop shop) {
            return new ShopResponse(shop.getId(), shop.getName(), shop.getSlug(), shop.getDescription(),
                    shop.getContactEmail(), shop.getContactPhone(), shop.getAddress(),
                    shop.getOwner().getId(), shop.getStatus());
        }
    }
}
