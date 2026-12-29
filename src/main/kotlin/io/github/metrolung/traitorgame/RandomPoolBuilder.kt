package io.github.metrolung.traitorgame

import io.github.metrolung.traitorgame.role.Role
import io.github.metrolung.traitorgame.role.RoleAlignment
import io.github.metrolung.traitorgame.role.roles.Survivor
import io.github.metrolung.traitorgame.role.roles.Traitor
import io.github.metrolung.traitorgame.trait.Trait
import org.bukkit.persistence.PersistentDataContainer
import org.checkerframework.common.returnsreceiver.qual.This
import kotlin.random.Random

class RandomPoolBuilder<T>(
    var size: Int,
    var default: () -> T,
    var random: Random = Random
) {
    private val samples = mutableListOf<Sample<T>>()
    private val sampleGroups = mutableMapOf<String, SampleGroup<T>>()

    fun setSize(size: Int): @This RandomPoolBuilder<T> {
        this.size = size
        return this
    }

    fun setRandom(random: Random = Random): @This RandomPoolBuilder<T> {
        this.random = random
        return this
    }

    fun setDefault(default: () -> T): @This RandomPoolBuilder<T> {
        this.default = default
        return this
    }

    fun addSample(
        count: Int,
        chance: Double = 1.0,
        group: String? = null,
        provider: () -> T
    ) {
        samples.add(Sample(
            count = count,
            chance = chance,
            group = group,
            provider = provider
        ))
    }

    fun addSampleGroup(
        id: String,
        priority: Double = 0.0
    ) {
        sampleGroups[id] = SampleGroup<T>(
            id = id,
            priority = priority,
            limit = null,
            groupDefault = null
        )
    }

    fun addSampleGroup(
        id: String,
        priority: Double = 0.0,
        limit: Int? = null,
        groupDefault: (() -> T)? = null
    ) {
        sampleGroups[id] = SampleGroup(
            id = id,
            priority = priority,
            limit = limit,
            groupDefault = groupDefault
        )
    }

    fun build(): List<T> {
        return newPool(size, samples, sampleGroups, random, default)
    }

    private data class SampleGroup<T>(
        val id: String,
        val priority: Double,
        val limit: Int?,
        val groupDefault: (() -> T)?
    )

    private data class Sample<T>(
        val count: Int,
        val chance: Double,
        val group: String?,
        val provider: () -> T
    )

    companion object {
        @JvmStatic
        private fun <T> newPool(size: Int, samples: List<Sample<T>>, sampleGroups: Map<String, SampleGroup<T>>, random: Random = Random, default: () -> T): List<T> {
            // Construct sample group that is associated with its contained samples
            val associatedSampleGroups = sortedMapOf<SampleGroup<T>?, MutableList<() -> T>>(Comparator { p0, p1 ->
                val priority0 = p0?.priority ?: Double.NEGATIVE_INFINITY
                val priority1 = p1?.priority ?: Double.NEGATIVE_INFINITY

                if (priority0 == priority1) {
                    return@Comparator p0.hashCode().compareTo(p1.hashCode())
                }

                priority1.compareTo(priority0)
            })

            // Add sample groups
            associatedSampleGroups[null] = mutableListOf()
            for (sampleGroup in sampleGroups.values) {
                associatedSampleGroups[sampleGroup] = mutableListOf()
            }

            // Add samples to each sample group association
            for ((count, chance, group, provider) in samples) {
                val sampleGroup = sampleGroups[group]
                val associatedSampleGroup = associatedSampleGroups[sampleGroup] ?: associatedSampleGroups[null]!!

                if (random.nextDouble() < chance) {
                    repeat(count) {
                        associatedSampleGroup.add(provider)
                    }
                }
            }

            // Apply limits to each group
            for ((sampleGroup, associatedSamples) in associatedSampleGroups) {
                associatedSamples.shuffle(random)

                val groupLimit: Int = sampleGroup?.limit ?: continue

                if (associatedSamples.size > groupLimit) {
                    // Drop extra samples if there are too many in a group
                    repeat(associatedSamples.size - groupLimit) {
                        associatedSamples.removeLast() // remove excess, since the list is already randomized it will just remove in a random order
                    }
                } else if ((associatedSamples.size < groupLimit) && (sampleGroup.groupDefault != null)) {
                    // Add defaults if group supports them
                    repeat(groupLimit - associatedSamples.size) {
                        associatedSamples.add(sampleGroup.groupDefault)
                    }
                    // we added more elements so reshuffle
                    associatedSamples.shuffle(random)
                }
            }

            // Construct all samples and add the items to resulting pool, breaking early if the resulting pool is the required size
            val resultingPool = mutableListOf<T>()

            for (associatedSamples in associatedSampleGroups.values) {
                for (sample in associatedSamples) {
                    if (resultingPool.size >= size) {
                        break
                    }

                    resultingPool.add(sample())
                }
            }

            // Add extra default items in case it's short of the required size
            if (resultingPool.size < size) {
                repeat(size - resultingPool.size) {
                    resultingPool.add(default())
                }
            }

            // Randomize the resulting pool
            resultingPool.shuffle(random)

            return resultingPool
        }
    }
}

fun generateRolePool(playerCount: Int, traitorCount: Int, evilNeutralCount: Int, passiveNeutralCount: Int): List<Role.Settings> {
    val rolePool = RandomPoolBuilder(
        size = playerCount,
        default = { Survivor.SETTINGS },
    )

    rolePool.addSampleGroup(
        "traitor",
        priority = 3.0,
        limit = traitorCount,
        groupDefault = { Traitor.SETTINGS }
    )

    rolePool.addSampleGroup(
        "evilNeutral",
        priority = 1.0,
        limit = evilNeutralCount
    )

    rolePool.addSampleGroup(
        "passiveNeutral",
        priority = 2.0,
        limit = passiveNeutralCount
    )

    rolePool.addSampleGroup(
        "survivor",
        priority = 0.0
    )

    for ((roleSettings, configs) in Registries.roleRegistry.registered.values) {
        val group = when (roleSettings.alignment) {
            RoleAlignment.TRAITOR -> "traitor"
            RoleAlignment.EVIL_NEUTRAL -> "evilNeutral"
            RoleAlignment.PASSIVE_NEUTRAL -> "passiveNeutral"
            RoleAlignment.SURVIVOR -> "survivor"
        }

        val samples = configs.getList("samples") ?: emptyList()
        for (sample in samples) {
            if (sample !is Map<*, *>) {
                continue
            }

            val count = sample["count"] as? Int ?: continue
            val chance = (sample["chance"] as Number).toDouble()

            rolePool.addSample(
                count = count,
                chance = chance,
                group = group,
                provider = { roleSettings }
            )
        }
    }

    return rolePool.build()
}

fun generatePrimaryTraitPool(playerCount: Int): List<Trait.Settings?> {
    val traitPool = RandomPoolBuilder<Trait.Settings?>(
        size = playerCount,
        default = { null }
    )

    for ((traitSettings, configs) in Registries.traitRegistry.registered.values) {
        val samples = configs.getList("samples") ?: emptyList()
        for (sample in samples) {
            if (sample !is Map<*, *>) {
                continue
            }

            val count = sample["count"] as? Int ?: continue
            val chance = (sample["chance"] as? Number ?: continue).toDouble()

            traitPool.addSample(
                count = count,
                chance = chance,
                provider = { traitSettings }
            )
        }
    }

    return traitPool.build()
}