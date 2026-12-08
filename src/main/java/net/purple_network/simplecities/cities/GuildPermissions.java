package net.purple_network.simplecities.cities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public class GuildPermissions {

    private permissionStatus mayChangeBlocks;
    private permissionStatus mayOpenContainers;
    private permissionStatus mayManagePermissions;
    private permissionStatus mayActInTheNameOfTheGuild;
    private permissionStatus mayManageMembers;
    private permissionStatus mayManageGuild;
    private permissionStatus mayAccessPrivateWarps;

    public GuildPermissions(){
        this.mayChangeBlocks = permissionStatus.AUTHORIZED;
        this.mayManagePermissions = permissionStatus.BLOCK;
        this.mayAccessPrivateWarps = permissionStatus.AUTHORIZED;
        this.mayManageGuild = permissionStatus.UNSET;
        this.mayManageMembers = permissionStatus.UNSET;
        this.mayActInTheNameOfTheGuild = permissionStatus.UNSET;
        this.mayOpenContainers = permissionStatus.UNSET;
    }
    public GuildPermissions(
            permissionStatus mayChangeBlocks,
            permissionStatus mayManageGuild,
            permissionStatus mayManagePermissions,
            permissionStatus mayAccessPrivateWarps,
            permissionStatus mayOpenContainers,
            permissionStatus mayManageMembers,
            permissionStatus mayActInTheNameOfTheGuild){
        this.mayChangeBlocks = mayChangeBlocks;
        this.mayManagePermissions = mayManagePermissions;
        this.mayAccessPrivateWarps = mayAccessPrivateWarps;
        this.mayManageGuild = mayManageGuild;
        this.mayManageMembers = mayManageMembers;
        this.mayActInTheNameOfTheGuild = mayActInTheNameOfTheGuild;
        this.mayOpenContainers = mayOpenContainers;
    }
    public static GuildPermissions fromCodec(permissionStatus mayChangeBlocks,
                                      permissionStatus mayManageGuild,
                                      permissionStatus mayManagePermissions,
                                      permissionStatus mayAccessPrivateWarps,
                                      permissionStatus mayOpenContainers,
                                      permissionStatus mayManageMembers,
                                      permissionStatus mayActInTheNameOfTheGuild)
            {
                return new GuildPermissions(
                        mayChangeBlocks,
                        mayManageGuild,
                        mayManagePermissions,
                        mayAccessPrivateWarps,
                        mayOpenContainers,
                        mayManageMembers,
                        mayActInTheNameOfTheGuild);
            }
    public static final Codec<GuildPermissions> CODEC =
            RecordCodecBuilder.create(guildPermissionsInstance -> guildPermissionsInstance.group(
                    permissionStatus.CODEC.fieldOf("mayChangeBlocks")
                            .forGetter(GuildPermissions::MayBreakBlocks),
                    permissionStatus.CODEC.fieldOf("mayManageGuild")
                            .forGetter(GuildPermissions::MayManageGuild),
                    permissionStatus.CODEC.fieldOf("mayManagePermissions")
                            .forGetter(GuildPermissions::MayManagePermissions),
                    permissionStatus.CODEC.fieldOf("mayAccessPrivateWarps")
                            .forGetter(GuildPermissions::MayAccessPrivateWarps),
                    permissionStatus.CODEC.fieldOf("mayOpenContainers")
                            .forGetter(GuildPermissions::MayOpenContainers),
                    permissionStatus.CODEC.fieldOf("mayManageMembers")
                            .forGetter(GuildPermissions::MayManageMembers),
                    permissionStatus.CODEC.fieldOf("mayActInTheNameOfTheGuild")
                            .forGetter(GuildPermissions::MayActInTheNameOfTheGuild)

                    ).apply(
                            guildPermissionsInstance, GuildPermissions::fromCodec
                    )
            );

    public permissionStatus MayManageGuild() {
        return this.mayManageGuild;
    }
    public permissionStatus MayBreakBlocks() {
        return this.mayChangeBlocks;
    }
    public permissionStatus MayManageMembers() {
        return this.mayManageMembers;
    }
    public permissionStatus MayAccessPrivateWarps() {
        return this.mayAccessPrivateWarps;
    }
    public permissionStatus MayManagePermissions() {
        return this.mayManagePermissions;
    }
    public permissionStatus MayOpenContainers() {
        return this.mayOpenContainers;
    }
    public permissionStatus MayActInTheNameOfTheGuild() {
        return this.mayActInTheNameOfTheGuild;
    }
    //                                                             //
    public void setManageMemberPermission(permissionStatus status){
        this.mayManageMembers = status;
    }
    public void setManageGuildPermission(permissionStatus status){
        this.mayManageGuild = status;
    }
    public void setManageMembersPermission(permissionStatus status){
        this.mayManageMembers = status;
    }
    public void setManagePermissionsPermission(permissionStatus status){
        this.mayManagePermissions = status;
    }
    public void setAccessPrivateWarpsPermission(permissionStatus status){
        this.mayAccessPrivateWarps = status;
    }
    public void setClaimGeneratorUsePermission(permissionStatus status){
        this.mayActInTheNameOfTheGuild = status;
    }
    public void setContainersPermission(permissionStatus status){
        this.mayOpenContainers = status;
    }
    public void setBlockPermission(permissionStatus status){
        this.mayChangeBlocks = status;
    }
    public List<permissionStatus> getPerms() {
        return List.of(this.mayChangeBlocks,
                this.mayManageGuild,
                this.mayManagePermissions,
                this.mayAccessPrivateWarps,
                this.mayOpenContainers,
                this.mayManageMembers,
                this.mayActInTheNameOfTheGuild);
    }
    public GuildPermissions setAllPerms(List<permissionStatus> perms){
        return new GuildPermissions(
                perms.getFirst(),
                perms.get(1),
                perms.get(2),
                perms.get(3),
                perms.get(4),
                perms.get(5),
                perms.getLast()
        );
    }
}
