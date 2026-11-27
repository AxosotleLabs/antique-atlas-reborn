package net.axolabs.antique_atlas_reborn.client.belt;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/**
 * Атлас сзади на левой половине пояса, в координатах торса (как у HumanoidModel.body): кольцо верхом впритык к спине
 * и на нём за верхний угол книга — две обложки, корешок и блок страниц, как книги Iron's Spells 'n Spellbooks.
 * Левая сторона игрока — +X, спина — +Z, вниз — +Y.
 */
public final class AtlasBeltModel {
    public static final float PIVOT_X = 3.3F;
    public static final float PIVOT_Y = 10.6F;
    public static final float PIVOT_Z = 2.0F;
    public static final float RING = 0.45F;
    public static final float RING_HEIGHT = 2.0F;
    private static final float RING_WIDTH = 2.0F;
    // книга висит за угол — чуть наискосок
    public static final float BOOK_TILT = -0.32F;

    /** Кольцо, верх — в начале координат, висит вниз (+Y) плашмя к спине. */
    public final ModelPart ring;
    /** Книга, угол с кольцом — в начале координат, книга уходит в -X, вниз и от спины (+Z). */
    public final ModelPart book;


    private AtlasBeltModel(ModelPart root) {
        this.ring = root.getChild("ring");
        this.book = root.getChild("book");
    }

    public static AtlasBeltModel create() {
        return new AtlasBeltModel(createLayer().bakeRoot());
    }

    private static LayerDefinition createLayer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();

        var x = RING_WIDTH / 2;
        var z = RING / 2;
        var side = RING_HEIGHT - 2 * RING;
        root.addOrReplaceChild("ring", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-x, 0.0F, -z, RING_WIDTH, RING, RING)
                .texOffs(40, 0).addBox(-x, RING_HEIGHT - RING, -z, RING_WIDTH, RING, RING)
                .texOffs(40, 0).addBox(-x, RING, -z, RING, side, RING)
                .texOffs(40, 0).addBox(x - RING, RING, -z, RING, side, RING), PartPose.ZERO);
        root.addOrReplaceChild("book", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10.0F, 0.0F, 0.0F, 10, 7, 1)
                .texOffs(0, 0).addBox(-10.0F, 0.0F, 3.0F, 10, 7, 1)
                .texOffs(0, 20).addBox(-10.0F, 0.0F, 1.0F, 10, 1, 2)
                .texOffs(0, 34).addBox(-9.0F, 1.0F, 1.0F, 8, 5, 2), PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }
}
