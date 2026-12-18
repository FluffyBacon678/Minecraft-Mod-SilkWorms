package com.fluffybacon.silkworms.entity;

import com.fluffybacon.silkworms.SilkwormsBalance;
import com.fluffybacon.silkworms.SilkwormsConfig;
import com.fluffybacon.silkworms.registry.ModEntities;
import com.fluffybacon.silkworms.registry.ModSounds;
import com.fluffybacon.silkworms.screen.MothSaddleScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.entity.Dismounting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.RideableInventory;
import net.minecraft.entity.ai.NoPenaltyTargeting;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
import net.minecraft.entity.ai.goal.AttackWithOwnerGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.TrackOwnerAttackerGoal;
import net.minecraft.entity.ai.goal.TrackTargetGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SingleStackInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * The adult stage: a gentle bee-sized flyer. Wild moths drift near the ground
 * and die of old age. Feed one cherry leaves a few times to tame it into a
 * permanent aerial companion: it orbits you softly, follows with catch-up
 * speed when you sprint or glide away, relocates through the air if it falls
 * far behind (no ground needed, unlike an Allay), occasionally lands to rest,
 * defends its owner and retreats from pursuers when badly hurt.
 */
public class SilkMothEntity extends TameableEntity implements RideableInventory {
	// Reactive revenge and owner-assist goals run independently of these proximity scans.
	private static final int THREAT_SCAN_TICKS = 10;
	private static final double BETA_TAMED_MAX_HEALTH = 12.0;
	private int lifeTicks;
	private int tameFeeds;
	private int flutterCooldown;
	private int wingDustCooldown;
	private int voiceCooldown;
	// Local to a single ride. Never persist auto-forward in the world save.
	private boolean cruiseActive;
	private float cruiseRamp;

	// Each observing client starts its animation when the server confirms a bite.
	private int lastFeedTick = -100;

	public SilkMothEntity(EntityType<? extends SilkMothEntity> entityType, World world) {
		super(entityType, world);
		this.moveControl = new FlightMoveControl(this, 20, true);
		this.lifeTicks = SilkwormsConfig.get().silkMothLifetimeSeconds * 20;
		// A flock loading together should not all call and shed wing dust on the first tick.
		voiceCooldown = 1 + random.nextInt(SilkwormsConfig.get().silkMothAmbientDelaySeconds * 20);
		flutterCooldown = 1 + random.nextInt(SilkwormsBalance.MOTH_FLUTTER_MIN_INTERVAL);
		wingDustCooldown = 1 + random.nextInt(SilkwormsBalance.MOTH_WINGDUST_MIN_INTERVAL);
		this.setPersistent();
		this.setNoGravity(true); // hovers gently instead of falling
	}

	public static DefaultAttributeContainer.Builder createSilkMothAttributes() {
		// Animal attributes include TEMPT_RANGE, required by the wild cherry-leaf goal.
		return AnimalEntity.createAnimalAttributes()
				.add(EntityAttributes.MAX_HEALTH, SilkwormsBalance.SILK_MOTH_MAX_HEALTH)
				.add(EntityAttributes.MOVEMENT_SPEED, SilkwormsBalance.SILK_MOTH_MOVEMENT_SPEED)
				.add(EntityAttributes.FLYING_SPEED, SilkwormsBalance.SILK_MOTH_FLYING_SPEED)
				.add(EntityAttributes.ATTACK_DAMAGE, SilkwormsBalance.MOTH_ATTACK_DAMAGE);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(0, new RetreatWhenWoundedGoal());
		this.goalSelector.add(1, new MeleeAttackGoal(this, 1.4, true) {
			@Override
			public boolean canStart() {
				return canFight() && super.canStart();
			}

			@Override
			public boolean shouldContinue() {
				return canFight() && super.shouldContinue();
			}
		});
		// A pair must be able to approach each other before returning to their owners.
		this.goalSelector.add(2, new AnimalMateGoal(this, 1.0) {
			@Override
			public boolean shouldContinue() {
				return super.shouldContinue() && canBreedWith(mate);
			}

			@Override
			public void stop() {
				super.stop();
				getNavigation().stop();
			}
		});
		// Tamed moths answer only their owner's leaves, via FollowOwnerFlightGoal.
		this.goalSelector.add(2, new TemptGoal(this, SilkwormsBalance.MOTH_TEMPT_SPEED,
				stack -> stack.isOf(Items.CHERRY_LEAVES), false) {
			@Override
			public boolean canStart() {
				return !isTamed() && !hasPassengers() && !isLeashed() && super.canStart();
			}

			@Override
			public boolean shouldContinue() {
				return !isTamed() && !hasPassengers() && !isLeashed() && super.shouldContinue();
			}
		});
		this.goalSelector.add(3, new FollowOwnerFlightGoal());
		this.goalSelector.add(4, new RestOnGroundGoal());
		this.goalSelector.add(5, new WanderFlyGoal());
		this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
		this.goalSelector.add(7, new LookAroundGoal(this));

		this.targetSelector.add(1, new DefendOwnerGoal());
		this.targetSelector.add(2, new RevengeGoal(this) {
			@Override
			public boolean canStart() {
				return canFight() && super.canStart();
			}

			@Override
			public boolean shouldContinue() {
				return canFight() && super.shouldContinue();
			}
		});
		this.targetSelector.add(3, new TrackOwnerAttackerGoal(this) {
			@Override
			public boolean canStart() {
				return canFight() && super.canStart();
			}

			@Override
			public boolean shouldContinue() {
				return canFight() && super.shouldContinue();
			}
		});
		this.targetSelector.add(4, new AttackWithOwnerGoal(this) {
			@Override
			public boolean canStart() {
				return canFight() && super.canStart();
			}

			@Override
			public boolean shouldContinue() {
				return canFight() && super.shouldContinue();
			}
		});
	}

	/** Apply the same exclusions to revenge, proactive defence and owner assistance. */
	@Override
	public boolean canTarget(LivingEntity target) {
		return target != this && !(target instanceof CreeperEntity || target instanceof GhastEntity
				|| target instanceof ArmorStandEntity || target instanceof SilkwormEntity
				|| target instanceof CocoonEntity) && !isTeammate(target) && super.canTarget(target);
	}

	@Override
	public boolean canAttackWithOwner(LivingEntity target, LivingEntity owner) {
		return owner != null && target != owner && !owner.isTeammate(target) && canTarget(target)
				&& !(target instanceof SilkMothEntity other && other.isTamed() && other.isOwner(owner));
	}

	public boolean areWingsActive() {
		return !isOnGround() || getVelocity().horizontalLengthSquared() > SilkwormsBalance.MOTH_WING_ACTIVE_SPEED_SQ;
	}

	public boolean prefersGroundNow() {
		return isTamed() && !hasPassengers() && getTarget() == null && getEntityWorld().isDay();
	}

	@Override
	protected Box getAttackBox(double margin) {
		return super.getAttackBox(margin + SilkwormsBalance.MOTH_ATTACK_REACH_BONUS);
	}

	public boolean canFight() {
		return !hasPassengers() && !isWounded();
	}

	public boolean isWounded() {
		return getHealth() <= getMaxHealth() * SilkwormsBalance.MOTH_LOW_HEALTH_FRACTION;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		// Use the configurable timer instead of playing a second vanilla ambient call.
		return null;
	}

	private void tickVoice() {
		if (--voiceCooldown > 0) return;
		int delay = Math.max(20, SilkwormsConfig.get().silkMothAmbientDelaySeconds * 20);
		voiceCooldown = delay + random.nextInt((int) (delay * SilkwormsBalance.MOTH_VOICE_JITTER_FRACTION) + 1);
		playSound(ModSounds.SILK_MOTH_AMBIENT, getSoundVolume(), getSoundPitch());
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.SILK_MOTH_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.SILK_MOTH_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return SilkwormsConfig.get().soundVolume();
	}

	@Override
	public SoundCategory getSoundCategory() {
		return SilkwormsConfig.get().independentSoundVolume ? SoundCategory.MASTER : super.getSoundCategory();
	}

	@Override
	protected EntityNavigation createNavigation(World world) {
		BirdNavigation navigation = new BirdNavigation(this, world);
		navigation.setCanSwim(false);
		return navigation;
	}

	@Override
	public boolean handleFallDamage(double fallDistance, float damagePerDistance, DamageSource damageSource) {
		return false; // fluttering things don't take fall damage
	}

	@Override
	public void handleStatus(byte status) {
		if (status == EntityStatuses.SET_SHEEP_EAT_GRASS_TIMER_OR_PRIME_TNT_MINECART) {
			lastFeedTick = age;
			return;
		}
		super.handleStatus(status);
		// Taming and entering love mode both use vanilla particle cues.
		if (status == EntityStatuses.ADD_NEGATIVE_PLAYER_REACTION_PARTICLES
				|| status == EntityStatuses.ADD_BREEDING_PARTICLES
				|| status == EntityStatuses.ADD_POSITIVE_PLAYER_REACTION_PARTICLES) {
			lastFeedTick = age;
		}
	}

	public int getLastFeedAnimationTick() {
		return lastFeedTick;
	}

	@Override
	public ActionResult interactMob(PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (stack.isOf(Items.CHERRY_LEAVES)) {
			if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
				if (!this.isTamed()) {
					if (!SilkwormsConfig.get().enableMothTaming) {
						return super.interactMob(player, hand); // phase-out: no consume
					}
					// Untamed: a cherry-leaf feed always advances taming.
					if (!player.isCreative()) {
						stack.decrement(1);
					}
					this.tameFeeds++;
					if (this.tameFeeds >= SilkwormsBalance.MOTH_TAME_FEEDS) {
						this.setTamedBy(player);
						// A display moth adopted by a player can fly and survives preview cleanup.
						if (removeCommandTag("silkworms_compare")) setAiDisabled(false);
						serverWorld.sendEntityStatus(this, EntityStatuses.ADD_POSITIVE_PLAYER_REACTION_PARTICLES);
						playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
								SilkwormsBalance.TAME_SUCCESS_VOLUME * getSoundVolume(), 1.0F);
					} else {
						serverWorld.sendEntityStatus(this, EntityStatuses.ADD_NEGATIVE_PLAYER_REACTION_PARTICLES);
					}
					serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
							this.getX(), this.getY() + 0.3, this.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
					return ActionResult.SUCCESS_SERVER;
				}
				// A healing bite never also starts breeding, even when it tops up health.
				if (this.getHealth() >= this.getMaxHealth()) {
					if (!readyToMate() || !canEat()) return ActionResult.PASS;
					stack.decrementUnlessCreative(1, player);
					lovePlayer(player);
					return ActionResult.SUCCESS_SERVER;
				}
				this.heal(SilkwormsBalance.MOTH_FEED_HEAL);
				serverWorld.sendEntityStatus(this, EntityStatuses.SET_SHEEP_EAT_GRASS_TIMER_OR_PRIME_TNT_MINECART);
				if (!player.isCreative()) {
					stack.decrement(1);
				}
				serverWorld.spawnParticles(ParticleTypes.HEART,
						this.getX(), this.getY() + 0.3, this.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
				return ActionResult.SUCCESS_SERVER;
			}
			return ActionResult.SUCCESS;
		}
		if (!isTamed() || !isOwner(player)) return super.interactMob(player, hand);
		if (player.isSneaking()) {
			openInventory(player);
			return ActionResult.SUCCESS;
		}
		// Creative players keep the saddle in hand and can click again to mount.
		if (stack.isOf(Items.SADDLE) && !hasStackEquipped(EquipmentSlot.SADDLE)) {
			if (!getEntityWorld().isClient()) {
				equipLootStack(EquipmentSlot.SADDLE, stack.splitUnlessCreative(1, player));
			}
			return ActionResult.SUCCESS;
		}
		if (!hasSaddleEquipped()) {
			// Let the off hand equip a saddle when the main hand is empty.
			if (hand == Hand.MAIN_HAND && player.getOffHandStack().isOf(Items.SADDLE)) return ActionResult.PASS;
			if (!getEntityWorld().isClient()) player.sendMessage(Text.translatable("silkworms.moth.needs_saddle"), true);
			return ActionResult.SUCCESS;
		}
		if (!SilkwormsConfig.get().enableMothRiding || isLeashed() || hasPassengers()) return ActionResult.PASS;
		if (!getEntityWorld().isClient()) player.startRiding(this);
		return ActionResult.SUCCESS;
	}

	@Override
	public boolean hasSaddleEquipped() {
		// The vanilla saddle's generic entity list excludes moths. Equipping is owner-only here.
		return getEquippedStack(EquipmentSlot.SADDLE).isOf(Items.SADDLE);
	}

	@Override
	protected boolean canRemoveSaddle(PlayerEntity player) {
		return isTamed() && isOwner(player) && super.canRemoveSaddle(player);
	}

	@Override
	public void openInventory(PlayerEntity player) {
		if (getEntityWorld().isClient() || !isAlive() || !isTamed() || !isOwner(player)) return;
		player.openHandledScreen(new ExtendedScreenHandlerFactory<Integer>() {
			@Override
			public Integer getScreenOpeningData(ServerPlayerEntity serverPlayer) {
				return getId();
			}

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity viewer) {
				return new MothSaddleScreenHandler(syncId, inventory, new SaddleInventory(), SilkMothEntity.this);
			}

			@Override
			public Text getDisplayName() {
				return Text.translatable("container.silkworms.moth_saddle");
			}
		});
	}

	/** The screen and right-click use one vanilla equipment stack, including its custom name. */
	private final class SaddleInventory implements SingleStackInventory {
		@Override
		public ItemStack getStack() {
			return getEquippedStack(EquipmentSlot.SADDLE);
		}

		@Override
		public void setStack(ItemStack stack) {
			equipLootStack(EquipmentSlot.SADDLE, stack);
			markDirty();
		}

		@Override
		public void markDirty() {
			if (!hasSaddleEquipped() && hasPassengers()) removeAllPassengers();
		}

		@Override
		public boolean canPlayerUse(PlayerEntity player) {
			return isTamed() && isOwner(player);
		}
	}

	// ---- Rideable mount (v0.5.0): mirrors the vanilla Happy Ghast control path ----

	@Nullable
	@Override
	public LivingEntity getControllingPassenger() {
		return this.isTamed() && hasSaddleEquipped()
				&& this.getFirstPassenger() instanceof PlayerEntity player && this.isOwner(player)
				? player
				: super.getControllingPassenger();
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return !hasPassengers() && hasSaddleEquipped() && isTamed()
				&& passenger instanceof PlayerEntity player && isOwner(player);
	}

	@Override
	public boolean canBeLeashed() {
		return !this.hasPassengers(); // never leash a moth that is being ridden
	}

	@Override
	public boolean canSprintAsVehicle() {
		// Let Minecraft recognize the bound sprint key and the player's double-tap window.
		return true;
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		cruiseActive = false;
		cruiseRamp = 0.0F;
	}

	@Override
	protected Vec3d getControlledMovementInput(PlayerEntity controllingPlayer, Vec3d movementInput) {
		float input = controllingPlayer.forwardSpeed;
		if (input < 0.0F || controllingPlayer.isSneaking() || isOnGround() || horizontalCollision) {
			cruiseActive = false;
		} else if (input > 0.0F && controllingPlayer.isSprinting()) {
			// Vanilla stops sprinting when forward is released. Keep flying until the rider brakes.
			cruiseActive = true;
		}
		cruiseRamp = MathHelper.lerp(
				cruiseActive ? SilkwormsBalance.MOUNT_CRUISE_RAMP_UP : SilkwormsBalance.MOUNT_CRUISE_RAMP_DOWN,
				cruiseRamp, cruiseActive ? 1.0F : 0.0F);

		float strafe = controllingPlayer.sidewaysSpeed;
		float up = 0.0F;
		float forward = 0.0F;
		if (cruiseActive || input != 0.0F) {
			// Flight follows the rider's look, aimed a few degrees above it so
			// glancing slightly at the ground still flies level; a clear
			// downward look still descends and looking up still climbs.
			float effectivePitch = MathHelper.clamp(
					controllingPlayer.getPitch() - SilkwormsBalance.MOUNT_PITCH_OFFSET_DEGREES,
					-89.0F, 89.0F);
			float speed = input < 0.0F ? -0.5F
					: MathHelper.lerp(cruiseRamp, 1.0F, SilkwormsBalance.MOUNT_CRUISE_MAX_MULTIPLIER);
			up = -MathHelper.sin(effectivePitch * (float) (Math.PI / 180.0)) * speed;
			forward = MathHelper.cos(effectivePitch * (float) (Math.PI / 180.0)) * speed;
		}
		if (controllingPlayer.isJumping()) {
			up += (float) SilkwormsBalance.MOUNT_JUMP_LIFT;
		}
		return new Vec3d(strafe, up, forward).multiply(3.9 * SilkwormsBalance.MOUNT_FLYING_SPEED);
	}

	@Override
	protected void tickControlled(PlayerEntity controllingPlayer, Vec3d movementInput) {
		super.tickControlled(controllingPlayer, movementInput);
		float yaw = this.getYaw();
		yaw += MathHelper.wrapDegrees(controllingPlayer.getYaw() - yaw) * 0.08F; // eased turn
		this.setRotation(yaw, controllingPlayer.getPitch() * 0.5F);
		this.lastYaw = this.bodyYaw = this.headYaw = yaw;
	}

	@Override
	public void travel(Vec3d movementInput) {
		if (this.getControllingPassenger() instanceof PlayerEntity) {
			this.travelFlying(movementInput, (float) (SilkwormsBalance.MOUNT_FLYING_SPEED * 5.0 / 3.0));
		} else {
			super.travel(movementInput);
		}
	}

	@Override
	public Vec3d updatePassengerForDismount(LivingEntity passenger) {
		World world = getEntityWorld();
		Vec3d top = new Vec3d(getX(), getBoundingBox().maxY, getZ());
		if (Dismounting.canPlaceEntityAt(world, top, passenger, EntityPose.STANDING)) return top;

		// A low ceiling can clear a seated rider but block a standing player.
		// Prefer dry, supported exits beside the moth before lowering the rider in place.
		for (int[] offset : Dismounting.getDismountOffsets(getHorizontalFacing())) {
			BlockPos pos = getBlockPos().add(offset[0], 0, offset[1]);
			Vec3d exit = Dismounting.findRespawnPos(passenger.getType(), world, pos, true);
			if (exit != null && world.getFluidState(pos).isEmpty()
					&& Dismounting.canPlaceEntityAt(world, exit, passenger, EntityPose.STANDING)) return exit;
		}
		if (Dismounting.canPlaceEntityAt(world, getEntityPos(), passenger, EntityPose.STANDING)) {
			return getEntityPos();
		}
		return super.updatePassengerForDismount(passenger);
	}

	/** Tamed moths become sturdier, permanent companions — and grow to mount
	 * size. The vanilla SCALE attribute scales model, hitbox and rider seat
	 * together and syncs/persists on its own. */
	@Override
	protected void updateAttributesForTamed() {
		EntityAttributeInstance maxHealth = this.getAttributeInstance(EntityAttributes.MAX_HEALTH);
		if (maxHealth != null) {
			if (this.isTamed()) {
				maxHealth.setBaseValue(SilkwormsBalance.MOTH_TAMED_MAX_HEALTH);
				this.setHealth((float) SilkwormsBalance.MOTH_TAMED_MAX_HEALTH);
			} else {
				maxHealth.setBaseValue(SilkwormsBalance.SILK_MOTH_MAX_HEALTH);
			}
		}
		EntityAttributeInstance scale = this.getAttributeInstance(EntityAttributes.SCALE);
		if (scale != null) {
			scale.setBaseValue(this.isTamed() ? SilkwormsBalance.TAMED_MOTH_SCALE : 1.0);
			this.calculateDimensions(); // refresh hitbox + seat immediately
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!(getEntityWorld() instanceof ServerWorld world) || !isAlive()) {
			return;
		}
		if (areWingsActive()) emitFlightAmbience(world);
		if (!isSilent()) tickVoice();
		// While ridden the rider has full control: pause AI targeting/navigation
		// so nothing fights the flight controls.
		if (this.hasPassengers()) {
			this.setTarget(null);
			this.getNavigation().stop();
			return;
		}
		// Only wild moths age; tamed companions never die of old age.
		if (!this.isTamed()) {
			if (this.lifeTicks > 0) {
				this.lifeTicks--;
			} else {
				dieNaturally();
			}
		}
	}

	private void dieNaturally() {
		if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
			serverWorld.spawnParticles(ParticleTypes.POOF, this.getX(), this.getY(), this.getZ(),
					8, 0.2, 0.2, 0.2, 0.02);
		}
		this.discard();
	}

	private void emitFlightAmbience(ServerWorld world) {
		if (--flutterCooldown <= 0) {
			flutterCooldown = SilkwormsBalance.MOTH_FLUTTER_MIN_INTERVAL
					+ random.nextInt(SilkwormsBalance.MOTH_FLUTTER_JITTER + 1);
			playSound(SoundEvents.ENTITY_PARROT_FLY, SilkwormsBalance.MOTH_FLUTTER_VOLUME * getSoundVolume(),
					0.9F + random.nextFloat() * 0.2F);
		}
		if (--wingDustCooldown <= 0) {
			wingDustCooldown = SilkwormsBalance.MOTH_WINGDUST_MIN_INTERVAL
					+ random.nextInt(SilkwormsBalance.MOTH_WINGDUST_JITTER + 1);
			world.spawnParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 0.2, getZ(),
					1, 0.15, 0.1, 0.15, 0.0);
		}
	}

	private boolean readyToMate() {
		return isAlive() && isTamed() && !hasPassengers() && getBreedingAge() == 0
				&& getHealth() >= getMaxHealth();
	}

	@Override
	public boolean isBreedingItem(ItemStack stack) {
		return isTamed() && stack.isOf(Items.CHERRY_LEAVES);
	}

	@Override
	public boolean canBreedWith(AnimalEntity other) {
		// Ownership controls saddles and riding, not which pair can reproduce.
		return other instanceof SilkMothEntity moth && super.canBreedWith(other)
				&& readyToMate() && moth.readyToMate();
	}

	@Nullable
	@Override
	public SilkwormEntity createChild(ServerWorld world, PassiveEntity partner) {
		if (!(partner instanceof SilkMothEntity moth) || !canBreedWith(moth)) return null;
		SilkwormEntity worm = new SilkwormEntity(ModEntities.SILKWORM, world);
		worm.setVariant(SilkwormVariant.pickWeighted(random));
		worm.setBaby(true);
		return worm;
	}

	@Override
	public void breed(ServerWorld world, AnimalEntity other) {
		if (!canBreedWith(other) || !canSee(other)) return;
		// Flying parents can be high above the ground. Find a dry place below either
		// parent so the newborn doesn't take fall damage or start underwater.
		Vec3d spot = nurserySpot(world, this);
		if (spot == null) spot = nurserySpot(world, other);
		if (spot == null) return;
		SilkwormEntity baby = createChild(world, other);
		if (baby == null) return;
		baby.refreshPositionAndAngles(spot.x, spot.y, spot.z, getYaw(), 0);
		// Vanilla handles both parents' cooldowns, hearts, credit and XP. Its
		// two-argument overload would spawn another child at the flying parent.
		if (world.spawnEntity(baby)) super.breed(world, other, baby);
	}

	@Nullable
	private static Vec3d nurserySpot(ServerWorld world, AnimalEntity parent) {
		Vec3d start = parent.getEntityPos().add(0, 0.15, 0);
		BlockHitResult floor = world.raycast(new RaycastContext(start, new Vec3d(start.x, world.getBottomY(), start.z),
				RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, parent));
		if (floor.getType() != HitResult.Type.BLOCK || !world.getFluidState(floor.getBlockPos()).isEmpty()) return null;
		return Dismounting.findRespawnPos(ModEntities.SILKWORM, world, BlockPos.ofFloored(floor.getPos()), true);
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.putInt("LifeTicks", this.lifeTicks);
		view.putInt("TameFeeds", this.tameFeeds);
		// Keep the old flags readable by 0.10. The full stack lives in vanilla equipment.
		view.putBoolean("HasSaddle", hasSaddleEquipped());
		view.putBoolean("SaddleMigrated", true);
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		this.lifeTicks = view.getInt("LifeTicks", SilkwormsConfig.get().silkMothLifetimeSeconds * 20);
		this.tameFeeds = view.getInt("TameFeeds", 0);
		if (isTamed()) {
			// Early v2 builds saved a lower base. Keep current HP, modifiers and custom bases intact.
			EntityAttributeInstance health = getAttributeInstance(EntityAttributes.MAX_HEALTH);
			if (health != null && health.getBaseValue() == BETA_TAMED_MAX_HEALTH) {
				health.setBaseValue(SilkwormsBalance.MOTH_TAMED_MAX_HEALTH);
			}
		}
		if (isTamed() && !hasStackEquipped(EquipmentSlot.SADDLE) && view.getBoolean("HasSaddle", false)) {
			equipLootStack(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
		}
	}

	/** Only search for mobs already pursuing a specific victim. Wounded moths flee even from creepers. */
	@Nullable
	private HostileEntity nearestPursuer(LivingEntity victim, double range) {
		HostileEntity closest = null;
		double closestDistance = Double.MAX_VALUE;
		Box area = getBoundingBox().expand(range, range / 2, range);
		for (HostileEntity mob : getEntityWorld().getEntitiesByClass(HostileEntity.class, area,
				mob -> mob.isAlive() && mob.getTarget() == victim)) {
			if (victim != this && !canAttackWithOwner(mob, victim)) continue;
			double distance = squaredDistanceTo(mob);
			if (distance < closestDistance) {
				closestDistance = distance;
				closest = mob;
			}
		}
		return closest;
	}

	private class DefendOwnerGoal extends TrackTargetGoal {
		private int nextScan;

		DefendOwnerGoal() {
			super(SilkMothEntity.this, false);
			setControls(EnumSet.of(Control.TARGET));
		}

		@Override
		public boolean canStart() {
			if (!isTamed() || !canFight() || age < nextScan) return false;
			nextScan = age + THREAT_SCAN_TICKS;
			LivingEntity owner = getOwner();
			if (owner == null || !owner.isAlive()) return false;
			target = nearestPursuer(owner, SilkwormsBalance.MOTH_DEFEND_RANGE);
			return target != null;
		}

		@Override
		public void start() {
			setTarget(target);
			super.start();
		}

		@Override
		public boolean shouldContinue() {
			return canFight() && super.shouldContinue();
		}
	}

	private class RetreatWhenWoundedGoal extends Goal {
		private HostileEntity chaser;
		private int nextScan;

		RetreatWhenWoundedGoal() {
			setControls(EnumSet.of(Control.MOVE));
		}

		@Override
		public boolean canStart() {
			if (hasPassengers() || !isWounded() || age < nextScan) return false;
			// A blocked escape route must not cause a full scan and path search every tick.
			nextScan = age + THREAT_SCAN_TICKS;
			chaser = nearestPursuer(SilkMothEntity.this, SilkwormsBalance.MOTH_RETREAT_SCAN_RANGE);
			return chaser != null;
		}

		@Override
		public boolean shouldContinue() {
			return isWounded() && !hasPassengers() && chaser.isAlive() && getNavigation().isFollowingPath();
		}

		@Override
		public void start() {
			setTarget(null);
			int distance = SilkwormsBalance.MOTH_RETREAT_DISTANCE;
			Vec3d spot = NoPenaltyTargeting.findFrom(SilkMothEntity.this, distance, distance / 2, chaser.getEntityPos());
			if (spot != null) {
				getNavigation().startMovingTo(spot.x, spot.y + 2, spot.z, SilkwormsBalance.MOTH_RETREAT_SPEED);
			}
		}

		@Override
		public void stop() {
			getNavigation().stop();
			chaser = null;
		}
	}

	/** Keep short flights on the moth's current side instead of crossing the owner's face. */
	private double angleFromOwner(LivingEntity owner) {
		double dx = getX() - owner.getX();
		double dz = getZ() - owner.getZ();
		return dx * dx + dz * dz < 0.25 ? random.nextDouble() * Math.PI * 2 : Math.atan2(dz, dx);
	}

	/** Pick a clear spot around the owner, trying other directions when up against a wall. */
	@Nullable
	private Vec3d companionSpot(LivingEntity owner, double angle, double radius, double height) {
		double turn = random.nextBoolean() ? Math.PI / 4 : -Math.PI / 4;
		double y = owner.getY() + height;
		for (int i = 0; i < 8; i++) {
			// Try straight ahead, then alternate left and right in 45 degree steps.
			int step = (i + 1) / 2;
			double a = angle + (i % 2 == 0 ? -step : step) * turn;
			double x = owner.getX() + Math.cos(a) * radius;
			double z = owner.getZ() + Math.sin(a) * radius;
			Box box = getDimensions(getPose()).getBoxAt(x, y, z);
			if (getEntityWorld().isSpaceEmpty(this, box)) return new Vec3d(x, y, z);
		}
		return null;
	}

	/** Give the owner space by default. Cherry leaves call even a full-health pet into reach. */
	private class FollowOwnerFlightGoal extends Goal {
		private int updateCountdown;
		private boolean approachingFood;

		FollowOwnerFlightGoal() {
			this.setControls(EnumSet.of(Goal.Control.MOVE));
		}

		@Override
		public boolean canStart() {
			return needsMove(0.0);
		}

		@Override
		public boolean shouldContinue() {
			// Settle comfortably inside the band before yielding to idle movement.
			return needsMove(0.75);
		}

		private boolean needsMove(double margin) {
			if (!isTamed() || hasPassengers() || isLeashed()) return false;
			LivingEntity owner = getOwner();
			if (owner == null || !owner.isAlive()) return false;
			if (owner.isHolding(Items.CHERRY_LEAVES)) return true;
			double near = SilkwormsBalance.COMPANION_PERSONAL_SPACE + margin;
			double far = SilkwormsBalance.FOLLOW_START_DISTANCE - margin;
			// Daytime rests allow the owner to roam. Keep the normal response for fast travel.
			if (prefersGroundNow() && !owner.isGliding() && !(owner.getVehicle() instanceof SilkMothEntity)) {
				far = margin == 0 ? SilkwormsBalance.MOTH_FOLLOW_START_DISTANCE_DAY
						: SilkwormsBalance.MOTH_FOLLOW_STOP_DISTANCE_DAY;
			}
			double dx = getX() - owner.getX();
			double dz = getZ() - owner.getZ();
			return dx * dx + dz * dz < near * near || squaredDistanceTo(owner) > far * far;
		}

		@Override
		public void start() {
			this.updateCountdown = 0;
		}

		@Override
		public void stop() {
			SilkMothEntity.this.getNavigation().stop();
		}

		@Override
		public void tick() {
			LivingEntity owner = SilkMothEntity.this.getOwner();
			if (owner == null) return;
			boolean food = owner.isHolding(Items.CHERRY_LEAVES);
			if (food != approachingFood) {
				approachingFood = food;
				updateCountdown = 0;
				getNavigation().stop();
			}
			// Keep the MOVE goal while waiting for food so wandering cannot pull us away.
			Vec3d feedingSpot = food ? owner.getEntityPos().add(0, 0.8, 0) : null;
			if (feedingSpot != null && squaredDistanceTo(feedingSpot)
					<= SilkwormsBalance.FEEDING_DISTANCE * SilkwormsBalance.FEEDING_DISTANCE) {
				getNavigation().stop();
				return;
			}
			if (--updateCountdown > 0) return;
			double distance = SilkMothEntity.this.distanceTo(owner);
			boolean gliding = owner.isGliding();
			boolean ownerRidingMoth = owner.getVehicle() instanceof SilkMothEntity;
			boolean fastChase = gliding || ownerRidingMoth;
			// Fast-moving owners get frequent re-paths; teleport stays an
			// emergency fallback only (the tight threshold is elytra-only).
			this.updateCountdown = fastChase
					? SilkwormsBalance.FOLLOW_REPATH_FAST
					: SilkwormsBalance.FOLLOW_REPATH_NORMAL;
			double teleportAt = gliding
					? SilkwormsBalance.TELEPORT_DISTANCE_GLIDING
					: SilkwormsBalance.TELEPORT_DISTANCE;
			if (distance > teleportAt) {
				relocateNear(owner);
				return;
			}
			double speed;
			if (ownerRidingMoth) {
				speed = SilkwormsBalance.FOLLOW_SPEED_OWNER_RIDING_MOTH;
			} else if (gliding || distance > SilkwormsBalance.CATCHUP_DISTANCE) {
				speed = SilkwormsBalance.CATCHUP_SPEED;
			} else {
				speed = SilkwormsBalance.FOLLOW_SPEED;
			}
			Vec3d target = food ? feedingSpot
					: companionSpot(owner, angleFromOwner(owner), SilkwormsBalance.COMPANION_RADIUS, 1.0);
			// In a narrow passage, only aim at the owner if they're getting away.
			if (target == null) {
				if (distance <= SilkwormsBalance.FOLLOW_START_DISTANCE) return;
				target = owner.getEntityPos();
			}
			if (fastChase) {
				Vec3d velocity = (ownerRidingMoth ? owner.getVehicle() : owner).getVelocity();
				target = target.add(velocity.multiply(SilkwormsBalance.FOLLOW_LEAD_TICKS));
			}
			getNavigation().startMovingTo(target.x, target.y, target.z, 0, speed);
		}

		/** Teleports to open air near the owner — soft poof, no ground needed. */
		private void relocateNear(LivingEntity owner) {
			for (double radius : new double[]{SilkwormsBalance.COMPANION_RADIUS, 3.5, 1.5}) {
				Vec3d spot = companionSpot(owner, random.nextDouble() * Math.PI * 2, radius, 0.5 + random.nextDouble());
				if (spot != null) {
					if (SilkMothEntity.this.getEntityWorld() instanceof ServerWorld serverWorld) {
						serverWorld.spawnParticles(ParticleTypes.POOF,
								SilkMothEntity.this.getX(), SilkMothEntity.this.getY(), SilkMothEntity.this.getZ(),
								4, 0.1, 0.1, 0.1, 0.01);
					}
					SilkMothEntity.this.refreshPositionAndAngles(spot.x, spot.y, spot.z,
							SilkMothEntity.this.getYaw(), SilkMothEntity.this.getPitch());
					SilkMothEntity.this.getNavigation().stop();
					return;
				}
			}
		}
	}

	/**
	 * Land for a quiet rest. Issuing a bird navigation request here would
	 * re-enable flight before grooming and the post-nap stretch can finish.
	 */
	private class RestOnGroundGoal extends Goal {
		private int restTicks;

		RestOnGroundGoal() {
			this.setControls(EnumSet.of(Goal.Control.MOVE));
		}

		@Override
		public boolean canStart() {
			if (SilkMothEntity.this.hasPassengers()
					|| !SilkMothEntity.this.getNavigation().isIdle()
					|| SilkMothEntity.this.getTarget() != null
					|| SilkMothEntity.this.random.nextInt(prefersGroundNow()
							? SilkwormsBalance.MOTH_REST_CHANCE_DAY : SilkwormsBalance.REST_CHANCE) != 0
					|| !isGroundNearby()) {
				return false;
			}
			if (SilkMothEntity.this.isTamed()) {
				LivingEntity owner = SilkMothEntity.this.getOwner();
				return owner != null && !owner.isGliding()
						&& SilkMothEntity.this.squaredDistanceTo(owner) < 100.0;
			}
			return true;
		}

		@Override
		public boolean shouldContinue() {
			if (this.restTicks <= 0 || hasPassengers() || SilkMothEntity.this.getTarget() != null) {
				return false;
			}
			if (SilkMothEntity.this.isTamed()) {
				LivingEntity owner = SilkMothEntity.this.getOwner();
				if (owner == null || SilkMothEntity.this.squaredDistanceTo(owner) > 144.0) {
					return false;
				}
			}
			return true;
		}

		@Override
		public void start() {
			this.restTicks = SilkwormsBalance.REST_MIN_TICKS + SilkMothEntity.this.random
					.nextInt(SilkwormsBalance.REST_MAX_TICKS - SilkwormsBalance.REST_MIN_TICKS + 1);
			if (prefersGroundNow()) restTicks *= SilkwormsBalance.MOTH_REST_DAY_MULTIPLIER;
			SilkMothEntity.this.setNoGravity(false); // settle down gently
			SilkMothEntity.this.getNavigation().stop();
		}

		@Override
		public void tick() {
			this.restTicks--;
		}

		@Override
		public void stop() {
			SilkMothEntity.this.setNoGravity(true);
			SilkMothEntity.this.getNavigation().stop();
			if (!hasPassengers()) SilkMothEntity.this.addVelocity(0.0, 0.15, 0.0);
		}

		private boolean isGroundNearby() {
			BlockPos pos = SilkMothEntity.this.getBlockPos();
			for (int i = 1; i <= 3; i++) {
				if (!SilkMothEntity.this.getEntityWorld().getBlockState(pos.down(i)).isAir()) {
					return true;
				}
			}
			return false;
		}
	}

	/**
	 * Wild moths wander near the ground. Companions take short flights
	 * around their owner, even when the owner is high above the ground.
	 */
	private class WanderFlyGoal extends Goal {
		WanderFlyGoal() {
			this.setControls(EnumSet.of(Goal.Control.MOVE));
		}

		@Override
		public boolean canStart() {
			return !SilkMothEntity.this.hasPassengers()
					&& !(isTamed() && isLeashed())
					&& SilkMothEntity.this.getNavigation().isIdle()
					&& SilkMothEntity.this.random.nextInt(prefersGroundNow()
							? SilkwormsBalance.MOTH_WANDER_START_CHANCE_DAY : SilkwormsBalance.WANDER_START_CHANCE) == 0;
		}

		@Override
		public boolean shouldContinue() {
			return !(isTamed() && isLeashed()) && !hasPassengers() && getNavigation().isFollowingPath();
		}

		@Override
		public void start() {
			var random = SilkMothEntity.this.random;
			LivingEntity owner = isTamed() ? getOwner() : null;
			if (owner != null && owner.isAlive()) {
				double turn = (random.nextBoolean() ? 1 : -1) * (0.4 + random.nextDouble() * 0.6);
				Vec3d spot = companionSpot(owner, angleFromOwner(owner) + turn,
						SilkwormsBalance.COMPANION_RADIUS + random.nextDouble() - 0.5, 0.5 + random.nextDouble() * 1.5);
				if (spot != null) getNavigation().startMovingTo(spot.x, spot.y, spot.z, 0, 1.0);
				return;
			}
			double x = getX() + (random.nextDouble() - 0.5) * 8.0;
			double y = getY() + (random.nextDouble() - 0.5) * 3.0;
			double z = getZ() + (random.nextDouble() - 0.5) * 8.0;
			// Keep flight a few blocks above the local surface at most.
			int surfaceY = SilkMothEntity.this.getEntityWorld().getTopY(
					Heightmap.Type.MOTION_BLOCKING, MathHelper.floor(x), MathHelper.floor(z));
			y = Math.min(y, surfaceY + SilkwormsBalance.WANDER_MAX_HEIGHT_ABOVE_GROUND);
			SilkMothEntity.this.getNavigation().startMovingTo(x, y, z, 1.0);
		}
	}
}
