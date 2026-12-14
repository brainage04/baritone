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

package baritone.pathing.precompute;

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
 * PrecomputedData is shared between searches and rebuilt only when the settings change, and it caches canWalkOn, which
 * reads BlockTags.CLIMBABLE when allowVines is on. A server or data pack that changes the tag leaves the settings
 * alone, so the table has to notice the tag on its own. Baritone.settings() needs a running client, so this tests the
 * tag snapshot the table compares, not the table.
 */
public class PrecomputedClimbableTagTest {

    @BeforeClass
    public static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void snapshotNoticesATagChange() {
        Map<TagKey<Block>, List<Holder<Block>>> before = snapshotTags();
        try {
            bindClimbable(Blocks.CAVE_VINES);
            PrecomputedData.ClimbableTag built = new PrecomputedData.ClimbableTag();
            assertTrue("nothing changed since it was built", built.isCurrent());

            bindClimbable(Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT);
            assertFalse("a member was added", built.isCurrent());

            bindClimbable(Blocks.OAK_PLANKS);
            assertFalse("same size, different member", built.isCurrent());

            bindClimbable(Blocks.CAVE_VINES);
            assertTrue("back to what it was built with", built.isCurrent());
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
