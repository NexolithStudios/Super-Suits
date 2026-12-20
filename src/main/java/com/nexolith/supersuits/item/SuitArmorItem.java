package com.nexolith.supersuits.item;

import com.nexolith.supersuits.client.renderer.SuitArmorRenderer;
import com.nexolith.supersuits.suit.SuitType;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

/** One piece of a suit. All four pieces of a suit share the suit's GeckoLib model. */
public class SuitArmorItem extends ArmorItem implements GeoItem {
  private static final RawAnimation MASK_OPEN =
    RawAnimation.begin().thenPlayAndHold("mask_open");
  private static final RawAnimation MASK_CLOSE =
    RawAnimation.begin().thenPlayAndHold("mask_close");

  private final SuitType suit;
  private final AnimatableInstanceCache cache =
    GeckoLibUtil.createInstanceCache(this);

  public SuitArmorItem(
    SuitType suit,
    Holder<ArmorMaterial> material,
    Type type,
    Properties properties
  ) {
    super(material, type, properties);
    this.suit = suit;
  }

  public SuitType suit() {
    return suit;
  }

  @Override
  public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
    consumer.accept(
      new GeoRenderProvider() {
        private GeoArmorRenderer<?> renderer;

        @Override
        public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(
          @Nullable T livingEntity,
          ItemStack itemStack,
          @Nullable EquipmentSlot equipmentSlot,
          @Nullable HumanoidModel<T> original
        ) {
          if (renderer == null) renderer = new SuitArmorRenderer(suit);
          return renderer;
        }
      }
    );
  }

  @Override
  public void registerControllers(
    AnimatableManager.ControllerRegistrar controllers
  ) {
    controllers.add(
      new AnimationController<>(this, "mask", 0, this::maskState)
    );
  }

  private PlayState maskState(AnimationState<SuitArmorItem> state) {
    if (getType() != Type.HELMET) return PlayState.STOP;
    ItemStack stack = state.getData(DataTickets.ITEMSTACK);
    boolean open =
      stack != null && stack.getOrDefault(ModComponents.MASK_OPEN.get(), false);
    return state.setAndContinue(open ? MASK_OPEN : MASK_CLOSE);
  }

  @Override
  public AnimatableInstanceCache getAnimatableInstanceCache() {
    return cache;
  }
}
