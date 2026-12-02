package klodovka.daamky.client.feature;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import klodovka.daamky.client.server.MarkerLevel;
import klodovka.daamky.client.server.MarkerServer;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD})
public @interface Danger {
    MarkerServer[] reasons();

    MarkerLevel level() default MarkerLevel.WARNING;
}
