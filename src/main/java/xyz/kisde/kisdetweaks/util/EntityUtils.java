package xyz.kisde.kisdetweaks.util;

import net.minecraft.entity.Entities;
import net.minecraft.entity.Entity;
import net.minecraft.resource.Identifier;
import xyz.kisde.kisdetweaks.config.Configs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import malilib.config.value.BlackWhiteList;
import malilib.util.restriction.UsageRestriction;

public class EntityUtils {
    public static boolean checkEntityBlackList(String name) {
        String[] s = name.split("\\.");

        return Configs.Generic.ENTITY_HIT_LIST.getValuesAsString().contains(s[s.length-1]);
    }

    //not used yet
    public static final UsageRestriction<Class <? extends Entity>> entityHitRestriction = new UsageRestriction<>();

    public static boolean checkEntityBlackList(Class <? extends Entity> entity) {
        return !entityHitRestriction.isAllowed(entity);
    }

    public static void updateEntityHitRestriction(BlackWhiteList<Class <? extends Entity>> list) {
        entityHitRestriction.setListContents(list);
    }

    public static String getEntityRegistryName(Class <? extends Entity > entity) {
        try {
            return Entities.REGISTRY.getKey(entity).toString();
        } catch (Exception e) {
            return "?";
        }
    }

    public static Class <? extends Entity > getEntityByRegistryName(String name) {
        try {
            return Entities.REGISTRY.get(new Identifier(name));
        } catch (Exception e) {
            return null;
        }
    }

    public static List<Class <? extends Entity>> getEntityList() {
        List<Class <? extends Entity>> entityList = new ArrayList<>();

        for (Class <? extends Entity> entity : Entities.REGISTRY) {
            entityList.add(entity);
        }

        entityList.sort(Comparator.comparing(EntityUtils::getEntityRegistryName));
        return entityList;
    }
}
