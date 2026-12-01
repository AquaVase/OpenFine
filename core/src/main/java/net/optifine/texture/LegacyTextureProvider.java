package net.optifine.texture;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import net.minecraft.client.renderer.texture.Dumpable;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** Registers OptiFine's owned and reloadable textures through the provider lifecycle. */
public final class LegacyTextureProvider implements TextureProvider<LegacyTextureProvider.State, TextureHandle> {
    private final TextureHandle texture;

    public LegacyTextureProvider(TextureHandle texture) {
        this.texture = texture;
    }

    @Override
    public State prepareState(ResourceManager resources, Identifier location) throws IOException {
        return new State(this.texture instanceof ReloadableTexture reloadable
                ? reloadable.loadContents(resources) : null);
    }

    @Override
    public State missingState() {
        return new State(this.texture instanceof ReloadableTexture ? TextureContents.createMissing() : null);
    }

    @Override
    public TextureHandle createTexture(State state, Identifier location) {
        if (state.contents != null && this.texture instanceof ReloadableTexture reloadable) {
            state.consumed = true;
            reloadable.apply(state.contents);
        }
        return this.texture;
    }

    @Override
    public void dumpContents(Identifier location, Path output, TextureHandle handle) {
        if (handle instanceof Dumpable dumpable) {
            try {
                dumpable.dumpContents(location, output);
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        }
    }

    @Override
    public void releaseTexture(TextureHandle handle) {
        handle.close();
    }

    public static final class State implements TextureProvider.IntermediaryResources {
        private final TextureContents contents;
        private boolean consumed;

        private State(TextureContents contents) {
            this.contents = contents;
        }

        @Override
        public void close() {
            if (!this.consumed && this.contents != null) {
                this.consumed = true;
                this.contents.close();
            }
        }
    }
}
