package avo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

public class RenderNpc extends RenderBiped<Npc> {
    public RenderNpc(RenderManager m) { super(m, new Model(), 0.5F); }

    @Override
    protected ResourceLocation getEntityTexture(Npc e) {
        return new ResourceLocation("avo", "textures/entity/npc" + e.kind() + ".png");
    }

    static class Model extends ModelBiped {
        @Override
        public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float s, Entity e) {
            super.setRotationAngles(swing, amount, age, yaw, pitch, s, e);
            int k = ((Npc) e).kind();
            float t = age + k * 37, wave = MathHelper.sin(t * 0.08F);
            bipedHead.rotateAngleZ = MathHelper.sin(t * 0.03F) * 0.08F;
            boolean near = Minecraft.getMinecraft().player != null && e.getDistanceSq(Minecraft.getMinecraft().player) < 49;
            if (near && t % 200 < 40) {                       // машет рукой
                bipedRightArm.rotateAngleX = -2.8F;
                bipedRightArm.rotateAngleZ = MathHelper.sin(t * 0.6F) * 0.35F;
            } else if (amount < 0.05F) {                      // своё занятие, когда стоит
                if (k == 0) bipedRightArm.rotateAngleX = -1.2F + wave * 0.15F;
                if (k == 1 && t % 300 > 200) { bipedRightArm.rotateAngleX = -2.6F; bipedRightArm.rotateAngleZ = -0.3F + MathHelper.sin(t * 0.5F) * 0.12F; }
                if (k == 2) { bipedHead.rotateAngleX += 0.2F; bipedRightArm.rotateAngleX = -1.0F; bipedLeftArm.rotateAngleX = -1.0F; }
                if (k == 3) { bipedRightArm.rotateAngleX = -0.9F + MathHelper.sin(t * 0.2F) * 0.3F; bipedLeftArm.rotateAngleX = -0.9F - MathHelper.sin(t * 0.2F) * 0.3F; }
            }
            copyModelAngles(bipedHead, bipedHeadwear);
        }
    }
}
