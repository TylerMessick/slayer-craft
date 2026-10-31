package com.messickmedia.slayercraft.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/**
 * Third-person two-handed katana stance (chudan). Registered as a new HumanoidModel.ArmPose through
 * META-INF/enumextensions.json. The vanilla swing animation still plays on top of it.
 */
public final class KatanaPose {
    public static final EnumProxy<HumanoidModel.ArmPose> KATANA = new EnumProxy<>(HumanoidModel.ArmPose.class,
            true, (IArmPoseTransformer) KatanaPose::apply);

    static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        boolean right = arm == HumanoidArm.RIGHT;
        int s = right ? 1 : -1;
        ModelPart main = right ? model.rightArm : model.leftArm;
        ModelPart other = right ? model.leftArm : model.rightArm;
        float yaw = model.head.yRot * 0.5f, pitch = model.head.xRot * 0.5f;
        main.xRot = -0.95f + pitch;
        main.yRot = -0.2f * s + yaw;
        main.zRot = 0;
        other.xRot = -1.05f + pitch;
        other.yRot = 0.62f * s + yaw;
        other.zRot = 0;
    }

    private KatanaPose() {}
}
