package net.purple_network.simplecities.cities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

public enum permissionStatus {
        UNSET,
        BLOCK,
        AUTHORIZED;
    public static final Codec<permissionStatus> CODEC =
            Codec.STRING.comapFlatMap(
                    name -> {
                        try {
                            return DataResult.success(permissionStatus.valueOf(name));
                        } catch (IllegalArgumentException e) {
                            return DataResult.error(
                                    () -> "Unknown PermissionStatus: " + name
                            );
                        }
                    },
                    permissionStatus::name
            );


    }