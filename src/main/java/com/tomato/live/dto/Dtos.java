package com.tomato.live.dto;
import com.tomato.live.entity.FoodOrder;
import com.tomato.live.enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class Dtos {
    private Dtos() { }

    public record LatLng(@NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
                         @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng) { }

    public record Register(@NotBlank @Email @Size(max = 150) String email,
                           @NotBlank @Size(min = 8, max = 72) String password,
                           @NotNull Role role, @Valid LatLng location) { }

    public record Login(@NotBlank String email, @NotBlank @Size(max = 72) String password) { }
    public record Token(Long id, String token, Role role) { }

    public record Item(@NotNull MenuItem itemCode, @NotNull @Min(1) @Max(20) Integer quantity) { }

    public record CreateOrder(@NotNull Long restaurantId,
                              @NotEmpty @Size(max = 20) List<@Valid @NotNull Item> items,
                              @NotNull @Valid LatLng drop) { }

    public record StatusChange(@NotNull OrderStatus status) { }

    public record OrderView(Long id, OrderStatus status, BigDecimal total, PaymentStatus paymentStatus,
                            Long restaurantId, Long riderId, Integer etaMinutes) {
        public static OrderView of(FoodOrder o, Integer eta) {
            return new OrderView(o.getId(), o.getStatus(), o.getTotal(), o.getPaymentStatus(),
                    o.getRestaurantId(), o.getRiderId(), eta);
        }
    }

    public record Created(OrderView order, boolean isNew) { }
    public record OfferView(Long offerId, Long orderId, Instant expiresAt) { }
    public record Offers(List<OfferView> offers) { }

    public record ActorsRequest(@NotNull @Min(0) @Max(500) Integer riders,
                                @NotNull @Min(0) @Max(500) Integer restaurants,
                                @NotNull @Min(0) @Max(500) Integer customers,
                                @NotNull @Valid LatLng near,
                                @NotNull @Min(1) @Max(5) Integer riderCapacity) { }

    public record RiderActor(Long id, String token, int capacity) { }
    public record Actor(Long id, String token) { }
    public record Actors(List<RiderActor> riders, List<Actor> restaurants, List<Actor> customers) { }

    public record Ask(Long orderId, @NotBlank @Size(max = 300) String question) { }
    public record Answer(Long orderId, OrderStatus status, DelayReason delayReason,
                         Integer etaMinutes, String answer, String source) { }
    public record Delay(Long orderId, OrderStatus status, DelayReason reason) { }
}