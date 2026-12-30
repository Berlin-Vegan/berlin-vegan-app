package org.berlinvegan.app

import kotlinx.serialization.json.Json

/** A new, empty store of the kind that the app uses on this platform. */
expect fun temporaryFileStore(): FileStore

/** The text of a file in the folder `testdata`, which the tests of the iOS app read too. */
expect fun readTestData(name: String): String

/** Fails for an unknown name in the file, so a typing mistake does not go unnoticed. */
inline fun <reified T> testData(name: String): T = Json.decodeFromString(readTestData(name))
