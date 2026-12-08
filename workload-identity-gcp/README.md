# WorkOS workload identity for Google Cloud

Lets the [WorkOS Kotlin SDK](../README.md#workload-identity) authenticate from Google Cloud without a stored API key. The provider asks the metadata server for an identity token for the workload's default service account, which the SDK exchanges for a WorkOS access token.

## Installation

Replace `VERSION` with the latest release of each artifact on Maven Central. This artifact is versioned separately from the SDK.

```kotlin
dependencies {
  implementation("com.workos:workos:VERSION")
  implementation("com.workos:workos-workload-identity-gcp:VERSION")
}
```

## Usage

```kotlin
import com.workos.workloadidentity.WorkloadIdentity
import com.workos.workloadidentity.WorkloadIdentityCredentials
import com.workos.workloadidentity.gcp.gcpMetadata

val credentials = WorkloadIdentityCredentials(
  identityTokenProvider = gcpMetadata(),
  clientId = "client_123",
  environmentId = "environment_123",
)
val workos = WorkloadIdentity.client(credentials)
```

The provider requests the token for the audience of the client, `urn:workos:client:<client_id>`. The credentials make this value from `clientId` and pass it to the provider, so you do not set an audience.

It works wherever the metadata server is reachable: Compute Engine, GKE, Cloud Run, Cloud Functions and App Engine. From Java, the factory is `GcpMetadata.gcpMetadata()`.

The request to the metadata server never goes through a proxy, whatever the JVM's proxy settings are. That server exists only inside the workload's own VM or container, so a proxy cannot reach it.

See [Workload identity](../README.md#workload-identity) in the SDK's README for every setting and for error handling.
