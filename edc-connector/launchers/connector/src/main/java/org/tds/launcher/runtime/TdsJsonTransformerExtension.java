package org.tds.launcher.runtime;

import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.types.TypeManager;
import org.eclipse.edc.transform.spi.TypeTransformerRegistry;
import org.eclipse.edc.transform.transformer.edc.to.JsonValueToGenericTypeTransformer;

import static org.eclipse.edc.spi.constants.CoreConstants.JSON_LD;

@Extension("TDS JSON Transformer Extension")
public class TdsJsonTransformerExtension implements ServiceExtension {

    @Inject
    private TypeTransformerRegistry typeTransformerRegistry;

    @Inject
    private TypeManager typeManager;

    @Override
    public String name() {
        return "TDS JSON Transformer Extension";
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        typeTransformerRegistry.register(new JsonValueToGenericTypeTransformer(typeManager, JSON_LD));
        context.getMonitor().info("Registered TDS JSON generic transformer for runtime DataAddress resolution.");
    }
}
