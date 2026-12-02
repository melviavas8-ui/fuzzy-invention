package klodovka.daamky.client.util;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.OptionInstance.ClampingLazyMaxIntRange;
import net.minecraft.client.OptionInstance.IntRange;
import net.minecraft.client.OptionInstance.UnitDouble;
import net.minecraft.sounds.SoundSource;
import klodovka.daamky.api.mixin.accessor.SimpleOptionAccessor;

public final class OptionsUtil {
    private OptionsUtil() {
    }

    public static <T> void resetToDefault(OptionInstance<T> simpleOption) {
        @SuppressWarnings("unchecked")
        T value2 = (T)((SimpleOptionAccessor)(Object)simpleOption).daamky$getDefaultValue();
        simpleOption.set(value2);
    }

    public static <T> boolean isDefault(OptionInstance<T> simpleOption) {
        Object object = ((SimpleOptionAccessor)(Object)simpleOption).daamky$getDefaultValue();
        return Objects.equals(simpleOption.get(), object);
    }

    public static OptionsUtil.SliderOption soundVolume(Minecraft minecraftClient, SoundSource soundCategory) {
        final OptionInstance simpleOption = minecraftClient.options.getSoundSourceOptionInstance(soundCategory);
        return new OptionsUtil.SliderOption() {
            @Override
            public float get() {
                return ((Double)simpleOption.get()).floatValue();
            }

            @Override
            public void set(float f) {
                simpleOption.set((double)Math.max(0.0F, Math.min(1.0F, f)));
            }

            @Override
            public void reset() {
                OptionsUtil.resetToDefault(simpleOption);
            }

            @Override
            public boolean isDefault() {
                return OptionsUtil.isDefault(simpleOption);
            }
        };
    }

    public static OptionsUtil.SliderOption doubleSlider(final OptionInstance<Double> simpleOption) {
        return new OptionsUtil.SliderOption() {
            @Override
            public float get() {
                return ((Double)simpleOption.get()).floatValue();
            }

            @Override
            public void set(float f) {
                simpleOption.set((double)f);
            }

            @Override
            public void reset() {
                OptionsUtil.resetToDefault(simpleOption);
            }

            @Override
            public boolean isDefault() {
                return OptionsUtil.isDefault(simpleOption);
            }
        };
    }

    public static OptionsUtil.SliderOption intSlider(final OptionInstance<Integer> simpleOption) {
        return new OptionsUtil.SliderOption() {
            @Override
            public float get() {
                return ((Integer)simpleOption.get()).floatValue();
            }

            @Override
            public void set(float f) {
                simpleOption.set(Math.round(f));
            }

            @Override
            public void reset() {
                OptionsUtil.resetToDefault(simpleOption);
            }

            @Override
            public boolean isDefault() {
                return OptionsUtil.isDefault(simpleOption);
            }
        };
    }

    public static OptionsUtil.SliderOption deferredIntSlider(final OptionInstance<Integer> simpleOption) {
        return new OptionsUtil.SliderOption() {
            private Integer pending;

            @Override
            public float get() {
                return this.pending != null ? this.pending.floatValue() : ((Integer)simpleOption.get()).floatValue();
            }

            @Override
            public void set(float f) {
                this.pending = Math.round(f);
            }

            @Override
            public void commit() {
                if (this.pending != null) {
                    int i = this.pending;
                    this.pending = null;
                    simpleOption.set(i);
                }
            }

            @Override
            public void reset() {
                this.pending = null;
                OptionsUtil.resetToDefault(simpleOption);
            }

            @Override
            public boolean isDefault() {
                return this.pending == null && OptionsUtil.isDefault(simpleOption);
            }
        };
    }

    public static int[] getIntRange(OptionInstance<Integer> simpleOption, int i, int i2) {
        Object object = simpleOption.values();
        if (object instanceof IntRange validatingIntSliderCallbacks) {
            return new int[]{validatingIntSliderCallbacks.minInclusive(), validatingIntSliderCallbacks.maxInclusive()};
        } else {
            return object instanceof ClampingLazyMaxIntRange maxSuppliableIntCallbacks ? new int[]{maxSuppliableIntCallbacks.minInclusive(), maxSuppliableIntCallbacks.maxInclusive()} : new int[]{i, i2};
        }
    }

    public static boolean isUnitRange(OptionInstance<Double> simpleOption) {
        Object object = simpleOption.values();
        return object instanceof UnitDouble;
    }

    public static OptionsUtil.BoolOption toggle(final OptionInstance<Boolean> simpleOption) {
        return new OptionsUtil.BoolOption() {
            @Override
            public boolean get() {
                return (Boolean)simpleOption.get();
            }

            @Override
            public void set(boolean flag) {
                simpleOption.set(flag);
            }

            @Override
            public void reset() {
                OptionsUtil.resetToDefault(simpleOption);
            }

            @Override
            public boolean isDefault() {
                return OptionsUtil.isDefault(simpleOption);
            }
        };
    }

    public interface BoolOption {
        boolean get();

        void set(boolean flag);

        default void reset() {
        }

        default boolean isDefault() {
            return true;
        }
    }

    public interface SliderOption {
        float get();

        void set(float f);

        default void reset() {
        }

        default boolean isDefault() {
            return true;
        }

        default void commit() {
        }
    }
}
