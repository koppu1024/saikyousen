package org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.saikyousen;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.saikyousen.mixin.AccessorEntity;
import org.exampleZZZZZZZZZZZZZZZZZZZZZZZZ.saikyousen.mixin.AccessorLivingEntity;

@Mod.EventBusSubscriber(modid = Saikyousen.MODID)
public class SaikyosenKillLogic {
    private static final String TARGET_TRAIN_NAME = "埼京線";

    private static final double FRONT_DISTANCE = 6.0;
    private static final double SIDE_WIDTH = 2.0;
    private static final double HEIGHT = 3.0;

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.level instanceof ServerLevel level)) return;

        for (Train train : Create.RAILWAYS.sided(level).trains.values()) {
            if (!TARGET_TRAIN_NAME.equals(train.name.getString())) continue;
            processTrain(level, train);
        }
    }
    private static void processTrain(ServerLevel level, Train train) {
        if (train.carriages.isEmpty()) return;

        Carriage frontCarriage = train.currentlyBackwards
                ? train.carriages.get(train.carriages.size() - 1)
                : train.carriages.get(0);

        CarriageContraptionEntity frontEntity = frontCarriage.anyAvailableEntity();
        if (frontEntity == null || frontEntity.level() != level) return;

        Vec3 pos = frontEntity.position();

        Vec3 moveDelta = pos.subtract(frontEntity.getPrevPositionVec());
        Vec3 forward = moveDelta.horizontalDistanceSqr() > 1.0E-6
                ? new Vec3(moveDelta.x, 0, moveDelta.z).normalize()
                : new Vec3(0, 0, 1);

        Vec3 frontCenter = pos.add(forward.scale(FRONT_DISTANCE / 2.0));
        AABB frontBox = new AABB(
                frontCenter.x - SIDE_WIDTH, pos.y - 1, frontCenter.z - SIDE_WIDTH,
                frontCenter.x + SIDE_WIDTH, pos.y + HEIGHT, frontCenter.z + SIDE_WIDTH
        );

        for (Entity target : level.getEntities(frontEntity, frontBox, SaikyosenKillLogic::isValidTarget)) {
            kill(level, target);
        }
    }


    private static boolean isValidTarget(Entity e) {
        if (e instanceof AbstractContraptionEntity) return false;
        return true;
    }

    //即死呼び出し
    private static void kill(ServerLevel level, Entity target) {
        target.hurt(level.damageSources().fellOutOfWorld(), 2_100_000_000F);
        DamageSource killSource = level.damageSources().genericKill();

        level.broadcastEntityEvent(target, (byte) 3);
        if (target instanceof LivingEntity living) {
         living.setPose(Pose.DYING); //死亡アニメーション
            ((AccessorLivingEntity) living).saikyousen$dropAllDeathLoot(killSource);
            living.setHealth(0.0F);
            living.die(level.damageSources().fellOutOfWorld());
            //即死ロジック（Mixin）呼び出し
            AccessorEntity accessor = (AccessorEntity) target;
            accessor.saikyousen$setRemovalReason(Entity.RemovalReason.KILLED);
            accessor.saikyousen$getLevelCallback().onRemove(Entity.RemovalReason.KILLED);
        }

        target.remove(Entity.RemovalReason.KILLED);
        target.setRemoved(Entity.RemovalReason.KILLED);
        target.onRemovedFromWorld();
        target.discard();

    }
}
