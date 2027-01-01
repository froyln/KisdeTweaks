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
    /**
     * The list takes entity ids, and class names such as EntityEnderCrystal like in earlier versions. The classes have
     * other names in the running game, so the class name is made from the entity's old id.
     */
    public static boolean isHitDisabled(Entity entity) {
        Identifier id = Entities.getKey(entity);
        if (id == null) return false;
        List<String> list = Configs.Generic.ENTITY_HIT_LIST.getValue();
        return list.contains(id.toString()) || list.contains(id.getPath()) || list.contains("Entity" + Entities.getName(id));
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
