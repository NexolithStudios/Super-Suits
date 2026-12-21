package com.nexolith.supersuits.advancement;

import com.nexolith.supersuits.SuperSuits;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Advancement triggers for suit events. Used in advancement JSON as "supersuits:<name>". */
public final class ModTriggers {
  public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
    DeferredRegister.create(Registries.TRIGGER_TYPE, SuperSuits.MOD_ID);

  /** Wearing all four pieces of one suit. */
  public static final DeferredHolder<
    CriterionTrigger<?>,
    SuitTrigger
  > SUIT_EQUIPPED = TRIGGERS.register("suit_equipped", SuitTrigger::new);

  /** A complete suit stored in a gantry and bound to the player. */
  public static final DeferredHolder<
    CriterionTrigger<?>,
    SuitTrigger
  > SUIT_DOCKED = TRIGGERS.register("suit_docked", SuitTrigger::new);

  /** A called suit reached the player (flew in or came by drop pod). */
  public static final DeferredHolder<
    CriterionTrigger<?>,
    SuitTrigger
  > SUIT_DELIVERED = TRIGGERS.register("suit_delivered", SuitTrigger::new);

  /** The faceplate opened or closed. */
  public static final DeferredHolder<
    CriterionTrigger<?>,
    SuitTrigger
  > MASK_TOGGLED = TRIGGERS.register("mask_toggled", SuitTrigger::new);

  private ModTriggers() {}
}
