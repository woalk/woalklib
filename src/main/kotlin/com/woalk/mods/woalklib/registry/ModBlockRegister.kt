package com.woalk.mods.woalklib.registry

import com.woalk.mods.woalklib.config.LibWideConfigReader
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry
import net.minecraft.client.color.block.BlockTintSources
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.Item
import net.minecraft.world.item.Rarity
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockBehaviour
import java.util.*

/**
 * A base class for classes that register [Block]s with the built-in `BLOCKS` registry,
 * including their [BlockItem]s, Creative Mode tabs and special behavior.
 *
 * @param T The type of [Block] that this subclass registers, in case you want to separate them thematically.
 *          Otherwise, just use [Block].
 */
abstract class ModBlockRegister <T: Block> : ModRegister<ModBlockRegister.BlockPreRegister<in T>, ModBlockRegister.RegisteredBlock<in T>, Block>(BuiltInRegistries.BLOCK), IModClientRegister {
    /**
     * A functional interface that corresponds to a [Block] constructor.
     */
    fun interface BlockFactory<B: Block> {
        operator fun invoke(properties: BlockBehaviour.Properties): B
    }
    /** A functional type that creates a fresh [BlockBehaviour.Properties] to use. */
    protected typealias BlockPropertyFactory = () -> BlockBehaviour.Properties
    /** A functional type that corresponds to a [BlockItem] constructor. */
    protected typealias BlockItemFactory = (Block, Item.Properties) -> BlockItem
    /** A functional type that modifies an existing [Item.Properties] in-place. */
    protected typealias ItemPropertyModifier = (Item.Properties) -> Unit

    /**
     * Represents a block queued for registration, with all information needed to perform the actual registration.
     *
     * @param blockGenerator A function that's called to create a new [Block] instance. Usually, the constructor.
     * @param blockPropertyGenerator A function that's called to create the [BlockBehaviour.Properties] of the [Block].
     * @param item The optional [ItemPreRegister] containing information about how to handle this block's [BlockItem].
     *             If `null`, no [BlockItem] is generated.
     */
    data class BlockPreRegister <B: Block> (
        val blockGenerator: BlockFactory<B>,
        val blockPropertyGenerator: BlockPropertyFactory,
        val item: ItemPreRegister? = null,
    ) {
        /**
         * Create a new instance of [BlockPreRegister].
         *
         * @param blockGenerator A function that's called to create a new [Block] instance. Usually, the constructor.
         * @param blockProperties The [BlockBehaviour.Properties] that shall be passed to the `blockGenerator`.
         * @param item The optional [ItemPreRegister] containing information about how to handle this block's
         *             [BlockItem].
         *             If `null`, no [BlockItem] is generated.
         */
        constructor(
            blockGenerator: BlockFactory<B>,
            blockProperties: BlockBehaviour.Properties,
            item: ItemPreRegister? = null,
            group: ResourceKey<CreativeModeTab>? = null
        ): this(blockGenerator, { blockProperties }, item)
    }

    /**
     * Represents registration information for [BlockItem]s.
     *
     * @param itemGenerator A function that's called to create a new instance of the [BlockItem].
     * @param itemProperties An instance of [Item.Properties] to assign to the [BlockItem].
     * @param group The optional [CreativeModeTab] to add this block to. If `null`, the item will not be added to a tab.
     *
     * @see BlockPreRegister.item
     */
    data class ItemPreRegister(
        val itemGenerator: BlockItemFactory,
        val itemProperties: Item.Properties,
        val group: ResourceKey<CreativeModeTab>? = null,
    )

    data class RegisteredBlock<B: Block>(
        val block: B,
        val item: BlockItem? = null,
        val itemId: ResourceKey<Item>? = null,
    ) {
        init {
            if (item != null) requireNotNull(itemId)
        }
    }

    /**
     * Information about flammability of an item.
     *
     * @see flammable
     */
    protected data class FlammableInfo(
        val burnValue: Int? = 300,
        val burn: Int = 30,
        val spread: Int = 20
    )

    private val flammableBlocks = LinkedList<Pair<Block, FlammableInfo>>()
    private val foliageBlocks = LinkedList<Block>()
    private val markerBlocks = HashSet<Block>()
    private val groupedBlocks = HashMap<ResourceKey<CreativeModeTab>, MutableList<Block>>()

    /**
     * A function that provides a fresh instance of the default [Item.Properties] that are used by this register.
     */
    protected open fun defaultItemSettings() = Item.Properties()

    /**
     * A function that provides a fresh instance of [defaultItemSettings] with [Rarity.EPIC].
     * This is used by [registerEpic].
     */
    protected open fun epicItemSettings() = defaultItemSettings().rarity(Rarity.EPIC)

    /**
     * The default Creative Mode tab that [BlockItem]s in this registry are added to using the convenience functions.
     */
    protected open var defaultCreativeModeTab = LibWideCreativeTabs.woalkItemsTabKey

    /**
     * The Creative Mode tab that "hidden items" should be added to.
     *
     * If [com.woalk.mods.woalklib.config.WoalkConfig.ignoreRestrictedItemRecommendations] is set to `true`,
     * this resolves to [defaultCreativeModeTab].
     * Otherwise, it resolves to `null`, adding them to no tab, making the item effectively hidden to players
     * without commands.
     */
    protected open fun hiddenCreativeModeTab() =
        if (LibWideConfigReader.woalkConfig.ignoreRestrictedItemRecommendations) defaultCreativeModeTab else null

    //region Helper methods for porting compatibility
    /**
     * Function to create a [BlockPreRegister] instance with backwards-compatible exploded syntax.
     *
     * @see BlockPreRegister
     * @see ItemPreRegister
     */
    protected fun defaultedBlock(
        blockGenerator: BlockFactory<T>,
        blockPropertyGenerator: BlockPropertyFactory,
        itemGenerator: BlockItemFactory? = ::BlockItem,
        itemProperties: Item.Properties? = defaultItemSettings(),
        group: ResourceKey<CreativeModeTab>? = defaultCreativeModeTab,
    ) = BlockPreRegister(
        blockGenerator,
        blockPropertyGenerator,
        if (itemGenerator != null && itemProperties != null) {
            ItemPreRegister(itemGenerator, itemProperties, group)
        } else null,
    )

    /**
     * Function to create a [BlockPreRegister] instance with backwards-compatible exploded syntax.
     * The created instance does not include an [ItemPreRegister], meaning no [BlockItem] will be created.
     *
     * @see BlockPreRegister
     * @see defaultedBlock
     */
    protected fun defaultedBlockWithoutItem(
        blockGenerator: BlockFactory<T>,
        blockPropertyGenerator: BlockPropertyFactory,
    ) = defaultedBlock(blockGenerator, blockPropertyGenerator, null, null, null)

    /**
     * Convenience function for block registration.
     *
     * @param id The path for the block's [Identifier].
     * @param block A [Block] constructor to tell which [Block] subclass to use for this block.
     *              If nonstandard constructor parameters are present, they need to be initialized here in a lambda.
     * @param properties The [BlockBehaviour.Properties] to assign to the [block].
     * @param item A [BlockItem] constructor to tell which [BlockItem] subclass to use for this block.
     *
     * @return The [Block] after it was instantiated and properties were assigned.
     */
    protected fun register(
        id: String,
        block: BlockFactory<T>,
        properties: BlockPropertyFactory,
        item: BlockItemFactory = ::BlockItem,
        itemProperties: Item.Properties = defaultItemSettings(),
    ): Block = register(id, defaultedBlock(block, properties, item, itemProperties)).block

    /**
     * Convenience function for block registration.
     * The item will be marked as [Rarity.EPIC] using [epicItemSettings].
     *
     * @param id The path for the block's [Identifier].
     * @param block A [Block] constructor to tell which [Block] subclass to use for this block.
     *              If nonstandard constructor parameters are present, they need to be initialized here in a lambda.
     * @param properties The [BlockBehaviour.Properties] to assign to the [block].
     * @param item A [BlockItem] constructor to tell which [BlockItem] subclass to use for this block.
     *
     * @return The [Block] after it was instantiated and properties were assigned.
     */
    protected fun registerEpic(
        id: String,
        block: BlockFactory<T>,
        properties: BlockPropertyFactory,
        item: BlockItemFactory = ::BlockItem,
        itemPropertyModifier: ItemPropertyModifier = {},
    ): Block =
        register(id, defaultedBlock(block, properties, item, epicItemSettings().apply(itemPropertyModifier))).block

    /**
     * Convenience function for block registration.
     * The item will not be added to the [defaultCreativeModeTab] unless
     * [com.woalk.mods.woalklib.config.WoalkConfig.ignoreRestrictedItemRecommendations]
     * is set to `true`.
     *
     * @param id The path for the block's [Identifier].
     * @param block A [Block] constructor to tell which [Block] subclass to use for this block.
     *              If nonstandard constructor parameters are present, they need to be initialized here in a lambda.
     * @param properties The [BlockBehaviour.Properties] to assign to the [block].
     * @param item A [BlockItem] constructor to tell which [BlockItem] subclass to use for this block.
     *
     * @return The [Block] after it was instantiated and properties were assigned.
     */
    protected fun registerHidden(
        id: String,
        block: BlockFactory<T>,
        properties: BlockPropertyFactory,
        item: BlockItemFactory = ::BlockItem,
        itemPropertyModifier: ItemPropertyModifier = {},
    ): Block = register(id, defaultedBlock(
        block, properties, item, epicItemSettings().apply(itemPropertyModifier), hiddenCreativeModeTab()
    )).block

    /**
     * Backwards-compatible function for block registration.
     * No [BlockItem] is registered for this block.
     *
     * @param id The path for the block's [Identifier].
     * @param block A [Block] constructor to tell which [Block] subclass to use for this block.
     *              If nonstandard constructor parameters are present, they need to be initialized here in a lambda.
     * @param properties The [BlockBehaviour.Properties] to assign to the [block].
     */
    protected fun registerNoItem(
        id: String,
        block: BlockFactory<T>,
        properties: BlockPropertyFactory,
    ): Block = register(id, BlockPreRegister(block, properties)).block
    //endregion

    //region Helper methods for special kinds of blocks
    /**
     * Mark this block as flammable, providing [info] about how much fuel it provides in a furnace.
     */
    protected fun flammable(block: Block, info: FlammableInfo = FlammableInfo()): Block {
        flammableBlocks.add(Pair(block, info))
        return block
    }

    /**
     * Mark a block as foliage, giving it a biome-specific tint similar to oak leaves.
     */
    protected fun foliage(block: Block): Block {
        foliageBlocks.add(block)
        return block
    }

    /**
     * Mark a block as having a marker item, i.e. it shows a particle when held where this block is placed in the world.
     *
     * @see MarkerRegistry
     */
    protected fun marker(block: Block): Block {
        markerBlocks.add(block)
        return block
    }
    //endregion

    override fun registerNow(
        key: ResourceKey<Block>,
        toRegister: RegisteredBlock<in T>
    ) {
        super.registerNow(key, toRegister)
        if (toRegister.item != null) {
            Registry.register(BuiltInRegistries.ITEM, toRegister.itemId!!, toRegister.item)
            if (markerBlocks.contains(toRegister.block)) {
                MarkerRegistry.markerItems.add(toRegister.item)
            }
            toRegister.block.asItem() // Populate reference for later use
        }
    }

    override fun registerWithKey(key: ResourceKey<Block>, toRegister: BlockPreRegister<in T>): RegisteredBlock<in T> {
        val block = toRegister.blockGenerator(toRegister.blockPropertyGenerator().setId(key))
        val (item, itemKey) = if (toRegister.item != null) {
            val itemKey = ResourceKey.create(Registries.ITEM, key.identifier())
            val item = toRegister.item.itemGenerator(block, toRegister.item.itemProperties.setId(itemKey))

            if (toRegister.item.group != null) {
                val groupSet = groupedBlocks.getOrPut(toRegister.item.group, ::LinkedList)
                groupSet.add(block)
            }

            Pair(item, itemKey)
        } else Pair(null, null)

        return RegisteredBlock(block, item, itemKey)
    }

    override fun onRegister(toRegister: RegisteredBlock<in T>) = toRegister.block

    override fun registerAll() {
        super.registerAll()
        for ((block, info) in flammableBlocks) {
            FlammableBlockRegistry.getDefaultInstance().add(block, info.burn, info.spread)
        }
        flammableBlocks.clear()
        for ((group, blocks) in groupedBlocks) {
            CreativeModeTabEvents.modifyOutputEvent(group).register {
                for (block in blocks) {
                    it.accept(block)
                }
            }
        }
        groupedBlocks.clear()
        markerBlocks.clear()
    }

    override fun registerAllClient() {
        BlockColorRegistry.register(listOf(BlockTintSources.foliage()), *foliageBlocks.toTypedArray())
        foliageBlocks.clear()
    }
}