/*
 * This file is part of Baritone.
 *
 * Baritone is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Baritone is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Baritone.  If not, see <https://www.gnu.org/licenses/>.
 */

package baritone.pathing.movement;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LivingEntity#onClimbable (LivingEntity.java:1584-1592) asks BlockTags.CLIMBABLE. This checks that isClimbable
 * follows the tag, leaves out scaffolding, and leaves out a tagged full block.
 */
public class ClimbableTagTest {

    @BeforeClass
    public static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void climbableFollowsTheTag() {
        Map<TagKey<Block>, List<Holder<Block>>> before = snapshotTags();
        try {
            bindClimbable(Blocks.SCAFFOLDING, Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT);
            assertFalse("scaffolding is in the tag but has a solid top, so it is not passable air",
                    MovementHelper.isClimbable(Blocks.SCAFFOLDING));
            assertTrue("cave vines are in BlockTags.CLIMBABLE", MovementHelper.isClimbable(Blocks.CAVE_VINES));
            assertTrue("cave vine plants are in BlockTags.CLIMBABLE", MovementHelper.isClimbable(Blocks.CAVE_VINES_PLANT));
            assertFalse("oak planks are not in the tag", MovementHelper.isClimbable(Blocks.OAK_PLANKS));

            // Different members prove the answer comes from the tag and not from another hardcoded list.
            bindClimbable(Blocks.TWISTING_VINES, Blocks.OAK_PLANKS);
            assertTrue(MovementHelper.isClimbable(Blocks.TWISTING_VINES));
            assertFalse("a tagged full block cannot be entered, so it is no fall protection",
                    MovementHelper.isClimbable(Blocks.OAK_PLANKS));
            assertFalse("ladder is not in this tag", MovementHelper.isClimbable(Blocks.LADDER));
        } finally {
            bindTags(before);
        }
    }

    private static Map<TagKey<Block>, List<Holder<Block>>> snapshotTags() {
        Map<TagKey<Block>, List<Holder<Block>>> snapshot = new LinkedHashMap<>();
        for (HolderSet.Named<Block> tag : ((MappedRegistry<Block>) BuiltInRegistries.BLOCK).getTags().toList()) {
            List<Holder<Block>> members = new ArrayList<>(tag.size());
            for (Holder<Block> holder : tag) {
                members.add(holder);
            }
            snapshot.put(tag.key(), members);
        }
        return snapshot;
    }

    private static void bindClimbable(Block... blocks) {
        List<Holder<Block>> holders = new ArrayList<>();
        for (Block block : blocks) {
            holders.add(block.builtInRegistryHolder());
        }
        bindTags(Map.of(BlockTags.CLIMBABLE, holders));
    }

    private static void bindTags(Map<TagKey<Block>, List<Holder<Block>>> tags) {
        ((MappedRegistry<Block>) BuiltInRegistries.BLOCK)
                .prepareTagReload(new TagLoader.LoadResult<>(Registries.BLOCK, tags)).apply();
    }
}
