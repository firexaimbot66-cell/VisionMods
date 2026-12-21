package org.polyfrost.compose.minecraft.render.blaze

//? if >= 26.3 {
//? if 26.3 {
/*import com.mojang.renderpearl.api.pipeline.ShaderSource
*///?} else
import com.mojang.blaze3d.pipeline.ShaderSource
import com.mojang.renderpearl.api.pipeline.ShaderType
import java.util.concurrent.ConcurrentHashMap
//? if >= 26.4
import net.minecraft.resources.FileToIdConverter
import net.minecraft.resources.Identifier

internal class JarShaderSource(private val delegate: ShaderSource) : ShaderSource {
    private val includes = ConcurrentHashMap<Identifier, ShaderSource.CachedIncludeSource>()

    override fun getShader(id: Identifier, type: ShaderType): String? {
        if (id.namespace != NAMESPACE) return delegate.getShader(id, type)
        //? if >= 26.4 {
        val file = FileToIdConverter("shaders", type.extension).idToFile(id)
        //?} else
        //val file = type.idConverter().idToFile(id)
        return read(file.path)
    }

    override fun getInclude(id: Identifier): ShaderSource.CachedIncludeSource? {
        if (id.namespace != NAMESPACE) return delegate.getInclude(id)
        return includes[id] ?: read("shaders/include/${id.path}")?.let { text ->
            includes.computeIfAbsent(id) { ShaderSource.CachedIncludeSource.create(id, text) }
        }
    }

    override fun close() {
        includes.values.forEach { it.close() }
        includes.clear()
        delegate.close()
    }

    private fun read(path: String): String? =
        JarShaderSource::class.java.getResourceAsStream("/assets/$NAMESPACE/$path")?.use { it.readBytes().toString(Charsets.UTF_8) }

    private companion object {
        const val NAMESPACE = "polycompose"
    }
}
//?}
