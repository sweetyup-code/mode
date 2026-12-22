package avo;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

public class RenderAvocado extends RenderLiving<EntityAvocado> {
    private static final ResourceLocation TEX = new ResourceLocation("avo", "textures/entity/avocado.png");

    public RenderAvocado(RenderManager m) { super(m, new Dog(), 0.4F); }

    @Override
    protected ResourceLocation getEntityTexture(EntityAvocado e) { return TEX; }

    static class Dog extends ModelBase {
        final ModelRenderer body, head, tail;
        final ModelRenderer[] legs = new ModelRenderer[4];

        Dog() {
            textureWidth = 64;
            textureHeight = 64;
            body = part(0, 0, -3, -3, -5, 6, 6, 10, 0, 16, 0);
            head = part(0, 16, -3, -4, -5, 6, 6, 5, 0, 13, -4);
            head.setTextureOffset(22, 16).addBox(-1.5F, -1, -7, 3, 3, 2);
            head.setTextureOffset(16, 48).addBox(-2, 2, -6.5F, 4, 4, 2);
            head.setTextureOffset(32, 48).addBox(-2.2F, -2.5F, -5.2F, 1, 1, 1);
            head.setTextureOffset(32, 48).addBox(1.2F, -2.5F, -5.2F, 1, 1, 1);
            head.setTextureOffset(32, 48).addBox(-0.5F, -1.2F, -7.2F, 1, 1, 1);
            head.setTextureOffset(32, 16).addBox(-4, -5, -3, 2, 4, 1);
            head.setTextureOffset(32, 16).addBox(2, -5, -3, 2, 4, 1);
            tail = part(40, 16, -1, -6, 0, 2, 6, 2, 0, 15, 4);
            for (int i = 0; i < 4; i++) {
                float x = i % 2 == 0 ? -2 : 2, z = i < 2 ? -3.5F : 3.5F;
                legs[i] = part(0, 32, -1, 0, -1, 2, 3, 2, x, 19, z);
                legs[i].setTextureOffset(0, 48).addBox(-1.05F, 3, -1.05F, 2, 2, 2);
            }
        }

        private ModelRenderer part(int u, int v, float x, float y, float z, int w, int h, int d,
                                   float px, float py, float pz) {
            ModelRenderer r = new ModelRenderer(this, u, v);
            r.addBox(x, y, z, w, h, d);
            r.setRotationPoint(px, py, pz);
            return r;
        }

        @Override
        public void render(Entity e, float swing, float amount, float age, float yaw, float pitch, float s) {
            head.rotateAngleY = yaw * 0.017453F;
            head.rotateAngleX = pitch * 0.017453F;
            head.rotateAngleZ = MathHelper.sin(age * 0.04F) * 0.12F;
            tail.rotateAngleX = -0.5F;
            tail.rotateAngleZ = MathHelper.sin(age * 0.5F) * 0.6F;
            for (int i = 0; i < 4; i++)
                legs[i].rotateAngleX = MathHelper.cos(swing * 0.66F + (i == 1 || i == 2 ? 3.14F : 0)) * 1.4F * amount;
            body.render(s);
            head.render(s);
            tail.render(s);
            for (ModelRenderer l : legs) l.render(s);
        }
    }
}
