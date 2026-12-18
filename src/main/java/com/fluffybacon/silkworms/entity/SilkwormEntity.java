package com.fluffybacon.silkworms.entity;

import com.fluffybacon.silkworms.SilkwormsBalance;
import com.fluffybacon.silkworms.SilkwormsConfig;
import com.fluffybacon.silkworms.entity.ai.EatGrassVegetationGoal;
import com.fluffybacon.silkworms.item.SilkwormBucketItem;
import com.fluffybacon.silkworms.registry.ModComponents;
import com.fluffybacon.silkworms.registry.ModEntities;
import com.fluffybacon.silkworms.registry.ModItems;
import com.fluffybacon.silkworms.registry.ModSounds;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.FollowParentGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A tiny, passive ground creature that grazes grass and ferns. Cherry
 * leaves lure worms, but only adult moths can reproduce.
 * Once full, it looks for a nearby block underside to hang from and pupates
 * into a {@link CocoonEntity} there — falling back to a ground cocoon if no
 * hang spot turns up in time, so worms in open plains never get stuck.
 */
public class SilkwormEntity extends AnimalEntity {
	private static final TrackedData<Integer> VARIANT =
			DataTracker.registerData(SilkwormEntity.class, TrackedDataHandlerRegistry.INTEGER);
	// A temporary visual cue while moving to a selected support, never a saved pose.
	private static final TrackedData<Boolean> PRE_COCOON =
			DataTracker.registerData(SilkwormEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

	private int eatenPlants;
	private int eatCooldown;
	@Nullable
	private BlockPos hangTarget;
	private int seekTicks;
	private int pupationRetryTicks;
	private int trailTick;
	// Client animation cue only. No saved or continuously tracked animation state.
	private int lastBite = -100;
	private int chewStartTick = -100;

	public SilkwormEntity(EntityType<? extends SilkwormEntity> entityType, World world) {
		super(entityType, world);
		this.eatCooldown = randomEatCooldown();
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(VARIANT, 0);
		builder.add(PRE_COCOON, false);
	}

	public boolean isPreCocoon() {
		return this.dataTracker.get(PRE_COCOON);
	}

	public SilkwormVariant getVariant() {
		return SilkwormVariant.byId(this.dataTracker.get(VARIANT));
	}

	public void setVariant(SilkwormVariant variant) {
		this.dataTracker.set(VARIANT, variant.getId());
	}

	/** Picks a weighted random colour morph the first time a worm spawns.
	 * Not called on world reload, so saved variants are preserved. */
	@Override
	public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty,
			SpawnReason spawnReason, @Nullable EntityData entityData) {
		setVariant(SilkwormVariant.pickWeighted(this.random));
		return super.initialize(world, difficulty, spawnReason, entityData);
	}

	public static DefaultAttributeContainer.Builder createSilkwormAttributes() {
		// TemptGoal reads the animal's temptation range.
		return AnimalEntity.createAnimalAttributes()
				.add(EntityAttributes.MAX_HEALTH, SilkwormsBalance.SILKWORM_MAX_HEALTH)
				.add(EntityAttributes.MOVEMENT_SPEED, SilkwormsBalance.SILKWORM_MOVEMENT_SPEED);
	}

	/** Wild worms require dry moss or nearby flora inside a lush cave. */
	public static boolean canSpawn(EntityType<SilkwormEntity> type, ServerWorldAccess world,
			SpawnReason reason, BlockPos pos, Random random) {
		// Check each pack member's actual position, including at biome borders.
		boolean wild = reason == SpawnReason.NATURAL || reason == SpawnReason.CHUNK_GENERATION;
		if (wild && !world.getBiome(pos).matchesKey(BiomeKeys.LUSH_CAVES)) {
			return false;
		}
		if (!world.getFluidState(pos).isEmpty()) {
			return false; // never spawn in water/lava
		}
		if (world.getBlockState(pos.down()).isOf(Blocks.MOSS_BLOCK) || hasLushFloraNearby(world, pos)) {
			return true;
		}
		return !wild && world.getBlockState(pos.down()).isIn(BlockTags.ANIMALS_SPAWNABLE_ON)
				&& world.getBaseLightLevel(pos, 0) > 8;
	}

	/** Small fixed check: lush flora at, above or beside the spawn spot. */
	private static boolean hasLushFloraNearby(ServerWorldAccess world, BlockPos pos) {
		return isLushFlora(world.getBlockState(pos))
				|| isLushFlora(world.getBlockState(pos.up()))
				|| isLushFlora(world.getBlockState(pos.north()))
				|| isLushFlora(world.getBlockState(pos.south()))
				|| isLushFlora(world.getBlockState(pos.east()))
				|| isLushFlora(world.getBlockState(pos.west()));
	}

	private static boolean isLushFlora(BlockState state) {
		return state.isOf(Blocks.MOSS_CARPET)
				|| state.isOf(Blocks.AZALEA)
				|| state.isOf(Blocks.FLOWERING_AZALEA)
				|| state.isOf(Blocks.CAVE_VINES)
				|| state.isOf(Blocks.CAVE_VINES_PLANT)
				|| state.isOf(Blocks.SPORE_BLOSSOM);
	}

	@Override
	protected void initGoals() {
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(1, new EscapeDangerGoal(this, 1.4));
		this.goalSelector.add(3, new TemptGoal(this, 1.1, stack -> stack.isOf(Items.CHERRY_LEAVES), false));
		this.goalSelector.add(4, new FollowParentGoal(this, 1.1));
		this.goalSelector.add(5, new EatGrassVegetationGoal(this));
		this.goalSelector.add(6, new WanderAroundFarGoal(this, 0.8));
		this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
		this.goalSelector.add(8, new LookAroundGoal(this));
	}

	private int randomEatCooldown() {
		SilkwormsConfig config = SilkwormsConfig.get();
		int min = config.eatCooldownMinSeconds * 20;
		int max = Math.max(min, config.eatCooldownMaxSeconds * 20);
		return min + this.random.nextInt(max - min + 1);
	}

	/** Babies cannot bank cocoon progress before adulthood. */
	public boolean isReadyToEat() {
		return !isBaby() && this.eatCooldown <= 0 && SilkwormsConfig.get().enableSilkwormGrowth
				&& this.eatenPlants < SilkwormsConfig.get().grassPlantsRequired;
	}

	/** Called by the eat goal after it removes one valid grass plant. */
	public void onAtePlant() {
		this.eatenPlants++;
		this.eatCooldown = randomEatCooldown();
		if (!isSilent() && getSoundVolume() > 0) {
			playSound(SoundEvents.BLOCK_GRASS_BREAK, SilkwormsBalance.SILKWORM_NIBBLE_VOLUME * getSoundVolume(),
					1.1F + random.nextFloat() * 0.2F);
		}
		showBite();
	}

	private void showBite() {
		getEntityWorld().sendEntityStatus(this, EntityStatuses.SET_SHEEP_EAT_GRASS_TIMER_OR_PRIME_TNT_MINECART);
	}

	@Override
	public void handleStatus(byte status) {
		if (status == EntityStatuses.SET_SHEEP_EAT_GRASS_TIMER_OR_PRIME_TNT_MINECART) {
			if (age - lastBite >= 10) chewStartTick = age;
			lastBite = age;
		} else {
			super.handleStatus(status);
		}
	}

	public int getLastBiteTick() {
		return lastBite;
	}

	public int getChewStartTick() {
		return chewStartTick;
	}

	private static boolean isFeedItem(ItemStack stack) {
		return stack.isOf(Items.SHORT_GRASS)
				|| stack.isOf(Items.TALL_GRASS)
				|| stack.isOf(Items.FERN)
				|| stack.isOf(Items.LARGE_FERN);
	}

	@Override
	public ActionResult interactMob(PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		// Buckets store colours only. Releasing a captured baby would skip its entire childhood.
		if (isBaby() && (stack.isOf(Items.BUCKET) || stack.isOf(ModItems.SILKWORM_BUCKET))) {
			return ActionResult.FAIL;
		}
		// Empty bucket -> silkworm bucket remembering this worm's variant.
		if (stack.isOf(Items.BUCKET)) {
			if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
				ItemStack filled = new ItemStack(ModItems.SILKWORM_BUCKET);
				filled.set(ModComponents.SILKWORM_VARIANTS, List.of(getVariant().getId()));
				filled.set(ModComponents.SILKWORM_COUNT, 1);
				SilkwormBucketItem.applyVisualCount(filled);
				player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, filled));
				serverWorld.playSound(null, this.getBlockPos(),
						SoundEvents.ITEM_BUCKET_FILL_FISH, SoundCategory.NEUTRAL, 1.0F, 1.0F);
				this.discard();
				return ActionResult.SUCCESS_SERVER;
			}
			return ActionResult.SUCCESS;
		}
		// Existing silkworm bucket with room -> scoop this worm in too.
		if (stack.isOf(ModItems.SILKWORM_BUCKET)) {
			int count = SilkwormBucketItem.getCount(stack);
			if (count < SilkwormsBalance.SILKWORM_BUCKET_CAPACITY) {
				if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
					// Build on the stored list, migrating a legacy count-only
					// bucket by filling its unknown worms with random variants.
					List<Integer> ids = new ArrayList<>(SilkwormBucketItem.getVariantIds(stack));
					while (ids.size() < count) {
						ids.add(SilkwormVariant.pickWeighted(this.random).getId());
					}
					ids.add(getVariant().getId());
					stack.set(ModComponents.SILKWORM_VARIANTS, List.copyOf(ids));
					stack.set(ModComponents.SILKWORM_COUNT, ids.size());
					SilkwormBucketItem.applyVisualCount(stack);
					serverWorld.playSound(null, this.getBlockPos(),
							SoundEvents.ITEM_BUCKET_FILL_FISH, SoundCategory.NEUTRAL, 1.0F, 1.0F);
					this.discard();
					return ActionResult.SUCCESS_SERVER;
				}
				return ActionResult.SUCCESS;
			}
			return ActionResult.PASS; // bucket is full
		}
		if (isFeedItem(stack)) {
			if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
				// The vanilla helper converts remaining ticks to seconds for growUp.
				boolean changed = false;
				if (isBaby()) {
					growUp(Math.max(1, toGrowUpAge(-getBreedingAge())), true);
					changed = true;
				} else if (SilkwormsConfig.get().enableSilkwormGrowth
						&& this.eatenPlants < SilkwormsConfig.get().grassPlantsRequired) {
					this.eatenPlants++;
					changed = true;
				} else if (this.getHealth() < this.getMaxHealth()) {
					this.heal(SilkwormsBalance.SILKWORM_FEED_HEAL);
					changed = true;
				}
				if (!changed) {
					return super.interactMob(player, hand); // full-grown + healthy: no effect, no consume
				}
				showBite();
				if (!player.isCreative()) {
					stack.decrement(1);
				}
				serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
						this.getX(), this.getY() + 0.3, this.getZ(), 4, 0.2, 0.2, 0.2, 0.02);
				return ActionResult.SUCCESS_SERVER;
			}
			return ActionResult.SUCCESS;
		}
		return super.interactMob(player, hand);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(getEntityWorld() instanceof ServerWorld serverWorld) || isRemoved()) return;
		if (this.eatCooldown > 0) {
			this.eatCooldown--;
		}
		if (!isBaby() && isCocoonReady()) {
			tickPupation();
		} else if (this.hangTarget != null) {
			setHangTarget(null);
		}
		if (!isRemoved()) emitSilkTrail(serverWorld);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource damageSource) {
		return ModSounds.SILKWORM_HURT;
	}

	@Nullable
	@Override
	protected SoundEvent getAmbientSound() {
		return isBaby() || isPreCocoon() ? null : ModSounds.SILKWORM_AMBIENT;
	}

	@Override
	public int getMinAmbientSoundDelay() {
		return SilkwormsConfig.get().silkwormAmbientDelaySeconds * 20;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.SILKWORM_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return SilkwormsConfig.get().soundVolume();
	}

	@Override
	public SoundCategory getSoundCategory() {
		return SilkwormsConfig.get().independentSoundVolume ? SoundCategory.MASTER : super.getSoundCategory();
	}

	/** Ordinary crawlers leave a faint fleck. A worm heading for its support leaves a denser trail. */
	private void emitSilkTrail(ServerWorld world) {
		boolean spinning = isPreCocoon();
		if (!spinning && (!isOnGround()
				|| getVelocity().horizontalLengthSquared() <= SilkwormsBalance.SILKWORM_TRAIL_MIN_SPEED_SQ)) {
			return;
		}
		int interval = SilkwormsConfig.get().scaledTrailInterval(spinning
				? SilkwormsBalance.SILKWORM_TRAIL_INTERVAL : SilkwormsBalance.SILKWORM_TRAIL_INTERVAL_IDLE);
		if (interval == Integer.MAX_VALUE || ++trailTick < interval) return;
		trailTick = 0;
		float yaw = getYaw() * MathHelper.RADIANS_PER_DEGREE;
		double behind = SilkwormsBalance.SILKWORM_TRAIL_BEHIND;
		world.spawnParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
				getX() + MathHelper.sin(yaw) * behind, getY() + SilkwormsBalance.SILKWORM_TRAIL_HEIGHT,
				getZ() - MathHelper.cos(yaw) * behind, spinning ? 2 : 1, 0.06, 0.01, 0.06, 0.0);
	}

	private void setHangTarget(@Nullable BlockPos target) {
		this.hangTarget = target;
		this.dataTracker.set(PRE_COCOON, target != null);
	}

	/**
	 * Full worms spend up to {@link SilkwormsBalance#HANG_SEEK_TIMEOUT} ticks
	 * looking for a block underside to hang from, crawling toward it once
	 * found; after the timeout they pupate right where they are.
	 */
	private void tickPupation() {
		if (this.pupationRetryTicks > 0 && --this.pupationRetryTicks > 0) return;
		if (this.seekTicks < SilkwormsBalance.HANG_SEEK_TIMEOUT) this.seekTicks++;
		World world = this.getEntityWorld();
		if (this.hangTarget != null && !CocoonEntity.canHangUnder(world, this.hangTarget)) {
			setHangTarget(null);
		}
		if (this.hangTarget == null && this.seekTicks % 20 == 0
				&& this.seekTicks < SilkwormsBalance.HANG_SEEK_TIMEOUT) {
			setHangTarget(findHangSupport());
		}
		if (this.hangTarget != null) {
			double dx = this.hangTarget.getX() + 0.5 - this.getX();
			double dz = this.hangTarget.getZ() + 0.5 - this.getZ();
			if (dx * dx + dz * dz < 2.25) {
				becomeCocoon(this.hangTarget);
				return;
			}
			// An unreachable but still valid ceiling must not trigger a path search every tick.
			if (this.seekTicks % 20 == 0 && this.getNavigation().isIdle()) {
				this.getNavigation().startMovingTo(
						this.hangTarget.getX() + 0.5, this.getY(), this.hangTarget.getZ() + 0.5, 1.0);
			}
		}
		if (this.seekTicks >= SilkwormsBalance.HANG_SEEK_TIMEOUT) {
			becomeCocoon(null);
		}
	}

	/** Samples a few random nearby positions for a valid hang support. */
	@Nullable
	private BlockPos findHangSupport() {
		BlockPos origin = this.getBlockPos();
		int r = SilkwormsBalance.HANG_SEARCH_RADIUS;
		for (int i = 0; i < SilkwormsBalance.HANG_SAMPLES_PER_ATTEMPT; i++) {
			BlockPos candidate = origin.add(
					this.random.nextInt(2 * r + 1) - r,
					1 + this.random.nextInt(SilkwormsBalance.HANG_SEARCH_HEIGHT),
					this.random.nextInt(2 * r + 1) - r);
			if (CocoonEntity.canHangUnder(this.getEntityWorld(), candidate)) {
				return candidate;
			}
		}
		return null;
	}

	/** Spawns the cocoon (hanging under {@code support} if given) and discards the worm. */
	private void becomeCocoon(@Nullable BlockPos support) {
		if (!(this.getEntityWorld() instanceof ServerWorld serverWorld)) {
			return;
		}
		CocoonEntity cocoon = new CocoonEntity(ModEntities.COCOON, serverWorld);
		cocoon.setVariant(getVariant()); // cocoon inherits the worm's colour
		if (support != null) {
			cocoon.refreshPositionAndAngles(support.getX() + 0.5,
					support.getY() - SilkwormsBalance.COCOON_HEIGHT, support.getZ() + 0.5,
					this.getYaw(), 0.0F);
			cocoon.startHanging();
		} else {
			cocoon.refreshPositionAndAngles(this.getX(), this.getY(), this.getZ(), this.getYaw(), 0.0F);
		}
		if (!serverWorld.spawnEntity(cocoon)) {
			// A server may reject the replacement. Keep the worm and retry in a second.
			this.pupationRetryTicks = 20;
			return;
		}
		serverWorld.spawnParticles(ParticleTypes.POOF, cocoon.getX(), cocoon.getY() + 0.3, cocoon.getZ(),
				6, 0.15, 0.15, 0.15, 0.01);
		if (!isSilent() && getSoundVolume() > 0) {
			serverWorld.playSound(null, cocoon.getBlockPos(), SoundEvents.BLOCK_WOOL_PLACE,
					getSoundCategory(), SilkwormsBalance.COCOON_FORM_VOLUME * getSoundVolume(),
					0.9F + random.nextFloat() * 0.15F);
		}
		this.discard();
	}

	@Override
	@Nullable
	public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
		return null;
	}

	@Override
	public boolean isBreedingItem(ItemStack stack) {
		return false;
	}

	@Override
	public boolean canBreedWith(AnimalEntity other) {
		return false;
	}

	private boolean isCocoonReady() {
		return SilkwormsConfig.get().enableSilkwormGrowth
				&& this.eatenPlants >= SilkwormsConfig.get().grassPlantsRequired;
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.putInt("EatenPlants", this.eatenPlants);
		view.putInt("EatCooldown", this.eatCooldown);
		view.putInt("SeekTicks", this.seekTicks);
		view.putInt("Variant", getVariant().getId());
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		// Beta 8 allowed worms to enter love mode. Do not resume that state.
		resetLoveTicks();
		this.eatenPlants = view.getInt("EatenPlants", 0);
		this.eatCooldown = view.getInt("EatCooldown", randomEatCooldown());
		this.seekTicks = Math.clamp(view.getInt("SeekTicks", 0), 0, SilkwormsBalance.HANG_SEEK_TIMEOUT);
		this.pupationRetryTicks = 0;
		// The previous support may have changed while this chunk was unloaded.
		setHangTarget(null);
		setVariant(SilkwormVariant.byId(view.getInt("Variant", 0)));
		// Repair worms saved with gravity disabled by the retired v0.8 climbing sequence.
		setNoGravity(false);
	}
}
