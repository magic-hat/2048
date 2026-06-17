# Compose + Kotlin libraries ship their own consumer R8/ProGuard rules, and this app uses
# no reflection or serialization libraries, so no custom keep rules are required.
# Keep this file as the place to add targeted keeps if the release smoke-test ever reveals
# a stripped class.
