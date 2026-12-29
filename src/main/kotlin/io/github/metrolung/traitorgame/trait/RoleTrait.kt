package io.github.metrolung.traitorgame.trait

import io.github.metrolung.traitorgame.role.Role

/**
 * A Trait that is meant to be exclusively given to a player with a role
 */
interface RoleTrait : Trait {
    val roleSettings: Role.Settings
}