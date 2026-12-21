package com.nexolith.supersuits.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nexolith.supersuits.suit.DeliveryMethod;
import com.nexolith.supersuits.suit.SuitType;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * A suit event (equipped, docked, delivered, mask toggled). One class, registered once per event
 * in {@link ModTriggers}. Conditions can narrow it to one suit or one delivery method.
 */
public class SuitTrigger extends SimpleCriterionTrigger<SuitTrigger.Instance> {
  private static final Codec<DeliveryMethod> DELIVERY =
    Codec.STRING.comapFlatMap(
      name ->
        Arrays.stream(DeliveryMethod.values())
          .filter(d -> d.name().equalsIgnoreCase(name))
          .findFirst()
          .map(DataResult::success)
          .orElseGet(() ->
            DataResult.error(() -> "Unknown delivery method '" + name + "'")
          ),
      d -> d.name().toLowerCase(Locale.ROOT)
    );

  @Override
  public Codec<Instance> codec() {
    return Instance.CODEC;
  }

  public void trigger(ServerPlayer player, SuitType suit) {
    trigger(player, instance -> instance.matches(suit));
  }

  public record Instance(
    Optional<ContextAwarePredicate> player,
    Optional<ResourceLocation> suit,
    Optional<DeliveryMethod> delivery
  ) implements SimpleCriterionTrigger.SimpleInstance {
    public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i ->
      i
        .group(
          EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(
            Instance::player
          ),
          ResourceLocation.CODEC.optionalFieldOf("suit").forGetter(
            Instance::suit
          ),
          DELIVERY.optionalFieldOf("delivery").forGetter(Instance::delivery)
        )
        .apply(i, Instance::new)
    );

    /** Any suit. */
    public static Instance any() {
      return new Instance(Optional.empty(), Optional.empty(), Optional.empty());
    }

    /** Only this suit. */
    public static Instance suit(SuitType type) {
      return new Instance(
        Optional.empty(),
        Optional.of(type.id()),
        Optional.empty()
      );
    }

    /** Any suit delivered this way. */
    public static Instance delivery(DeliveryMethod method) {
      return new Instance(
        Optional.empty(),
        Optional.empty(),
        Optional.of(method)
      );
    }

    boolean matches(SuitType type) {
      return (
        suit.map(id -> id.equals(type.id())).orElse(true) &&
        delivery.map(d -> d == type.delivery()).orElse(true)
      );
    }
  }
}
