package klodovka.daamky.api.mixin.resource;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import klodovka.daamky.client.ClientInfo;
import klodovka.daamky.client.util.crypto.AssetCrypto;

@Mixin(FallbackResourceManager.class)
public class NamespaceResourceManagerMixin {
    @Inject(method = "getResource", at = @At("RETURN"), cancellable = true)
    private void daamky$decryptResource(Identifier identifier, CallbackInfoReturnable<Optional<Resource>> callbackInfoReturnable) {
        if (ClientInfo.MOD_ID.equals(identifier.getNamespace())) {
            Optional<Resource> optionalResource = callbackInfoReturnable.getReturnValue();
            if (optionalResource != null && !optionalResource.isEmpty()) {
                callbackInfoReturnable.setReturnValue(Optional.of(daamky$wrap(optionalResource.get())));
            }
        }
    }

    @Inject(method = "getResourceStack", at = @At("RETURN"), cancellable = true)
    private void daamky$decryptAllResources(Identifier identifier, CallbackInfoReturnable<List<Resource>> callbackInfoReturnable) {
        if (ClientInfo.MOD_ID.equals(identifier.getNamespace())) {
            List<Resource> resources = callbackInfoReturnable.getReturnValue();
            if (resources != null && !resources.isEmpty()) {
                List<Resource> resources2 = new ArrayList<>(resources.size());

                for (Resource resource : resources) {
                    resources2.add(daamky$wrap(resource));
                }

                callbackInfoReturnable.setReturnValue(resources2);
            }
        }
    }

    @Inject(method = "listResources", at = @At("RETURN"), cancellable = true)
    private void daamky$decryptFound(String string, net.minecraft.server.packs.resources.ResourceManager.Selector predicate, CallbackInfoReturnable<Map<Identifier, Resource>> callbackInfoReturnable) {
        Map<Identifier, Resource> map = callbackInfoReturnable.getReturnValue();
        if (map != null && !map.isEmpty() && daamky$isOurs(map.keySet())) {
            map.replaceAll((identifier, resource2) -> daamky$wrap(resource2));
        }
    }

    @Inject(method = "listResourceStacks", at = @At("RETURN"), cancellable = true)
    private void daamky$decryptFoundAll(String string, net.minecraft.server.packs.resources.ResourceManager.Selector predicate, CallbackInfoReturnable<Map<Identifier, List<Resource>>> callbackInfoReturnable) {
        Map<Identifier, List<Resource>> map = callbackInfoReturnable.getReturnValue();
        if (map != null && !map.isEmpty() && daamky$isOurs(map.keySet())) {
            map.replaceAll((identifier, resources) -> {
                List<Resource> resources2 = new ArrayList<>(resources.size());

                for (Resource resource2 : resources) {
                    resources2.add(daamky$wrap(resource2));
                }

                return resources2;
            });
        }
    }

    private static boolean daamky$isOurs(Set<Identifier> identifiers) {
        Iterator iterator2 = identifiers.iterator();
        return iterator2.hasNext() && ClientInfo.MOD_ID.equals(((Identifier)iterator2.next()).getNamespace());
    }

    private static Resource daamky$wrap(Resource resource) {
        return new Resource(resource.source(), () -> AssetCrypto.wrap(resource.open()), resource::metadata);
    }
}
