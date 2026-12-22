package com.github.elimxim.flashcardsinspace.service.task

import kotlin.random.Random

private val adjectives = listOf(
    "Sleepy", "Wobbly", "Cosmic", "Grumpy", "Dizzy", "Fearless", "Fuzzy", "Jolly",
    "Sneaky", "Rusty", "Zippy", "Bouncy", "Clumsy", "Giggly", "Sparkly", "Lazy",
)

private val nouns = listOf(
    "Comet", "Nebula", "Quasar", "Rocket", "Meteor", "Pulsar", "Asteroid", "Satellite",
    "Moonwalker", "Stargazer", "Spacecat", "Astronaut", "Wormhole", "Supernova", "Martian", "Orbiter",
)

fun randomTaskName(random: Random = Random.Default) = "${adjectives.random(random)} ${nouns.random(random)}"
