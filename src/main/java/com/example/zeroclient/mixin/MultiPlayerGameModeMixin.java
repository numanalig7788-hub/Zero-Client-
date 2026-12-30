package com.example.zeroclient.mixin;

import com.example.zeroclient.module.impl.PracticeDummy;
import com.example.zeroclient.module.impl.ShieldBreaker;
import com.example.zeroclient.module.impl.SprintReset;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void onAttack(Player player, Entity target, CallbackInfo ci) {
        if (PracticeDummy.handleAttack(target)) {
            SprintReset.onAttack(target);
            ci.cancel();
            return;
        }
        ShieldBreaker.onManualAttack(target);
        SprintReset.onAttack(target);
    }
}
