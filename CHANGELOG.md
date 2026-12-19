# Changelog

## [8.1.0](https://github.com/workos/workos-kotlin/compare/v8.0.0...v8.1.0) (2026-12-19)


### Features

* **directory_sync:** Add directory sync API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **events:** Add enum `IssuerTrustType` ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **events:** SDK surface change: Parameter "type" became required on "new IssuerTrust" ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **multi_factor_auth:** Add MFA API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **multi_factor_auth:** Change MFA API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **organizations:** Add organization API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **organizations:** Change organization API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **pipes:** Add Pipes API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **pipes:** Change Pipes API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **sso:** Add SSO API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **user_management:** SDK surface change: Required parameter "organizationId" added to "new AuthorizedConnectApplicationListData" ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **user_management:** Update user management API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **webhooks:** Add webhook API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))


### Bug Fixes

* **events:** Update events API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **organizations:** Update organization API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **pipes:** Update Pipes API surface ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **user_management:** Update user management documentation ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))
* **vault:** Update vault documentation ([#488](https://github.com/workos/workos-kotlin/issues/488)) ([1c8cdbb](https://github.com/workos/workos-kotlin/commit/1c8cdbbbf239547b5664c33edfbf83d1def66cd0))

## [8.0.0](https://github.com/workos/workos-kotlin/compare/v7.7.0...v8.0.0) (2026-12-10)

### ⚠ BREAKING CHANGES

* The [v8 migration guide](https://github.com/workos/workos-kotlin/blob/main/docs/V8_MIGRATION_GUIDE.md) shows how to update your code for each breaking change in 8.0.0. Most of the changes are new names for generated symbols: `SSO` is now `Sso`, `SAML` is `Saml`, `JWT` is `Jwt`, `SCIM` is `Scim`, `MFA` is `Mfa`, and `PKCE` is `Pkce`. This renames 51 classes, 7 type aliases, 11 functions and 118 enum constants. The compiler reports most of the changes as an error. It gives no error for a call of `directorySync.listGroups` or `directorySync.listUsers` that has the directory as a positional argument. ([#484](https://github.com/workos/workos-kotlin/issues/484))
* **generated:** Generated types that contain an acronym have new names, for example SSO is now Sso and SSOTokenResponse is now SsoTokenResponse. The pipesProvider accessor is removed; its operations are on pipes.
* **session:** The session verifier now accepts each algorithm that the JWKS key of the token can verify, and not only `RS256`. It now ignores a JWKS entry that it cannot read. No public name, parameter or return type changes. ([#473](https://github.com/workos/workos-kotlin/issues/473))

### Features

* **generated:** Regenerate with oagen-emitters 0.26.0 ([7a61f97](https://github.com/workos/workos-kotlin/commit/7a61f97c1b27fdb2f2058c7373a6beac60f68200))
* **session:** accept each JWT algorithm that the JWKS key can verify ([#473](https://github.com/workos/workos-kotlin/issues/473)) ([b631d26](https://github.com/workos/workos-kotlin/commit/b631d26852588d2321e54e78a018321871604e53))
* **workload-identity:** Add workload identity federation ([#467](https://github.com/workos/workos-kotlin/issues/467)) ([eb7e0cd](https://github.com/workos/workos-kotlin/commit/eb7e0cd281ac0f0e08bc125866e28f1df2d58a8e))


### Bug Fixes

* **deps:crypto:** update dependency com.nimbusds:nimbus-jose-jwt to v10.11 ([#476](https://github.com/workos/workos-kotlin/issues/476)) ([aebcbd1](https://github.com/workos/workos-kotlin/commit/aebcbd11cba46fed7318abe555da083f7af98227))
* **deps:** update minor and patch updates ([#465](https://github.com/workos/workos-kotlin/issues/465)) ([cab185a](https://github.com/workos/workos-kotlin/commit/cab185ac6af118926e79a8acffde520260b5e944))
* generate idempotency keys per request ([#469](https://github.com/workos/workos-kotlin/issues/469)) ([05d62eb](https://github.com/workos/workos-kotlin/commit/05d62ebb8a18f5c954690d7f3f3db123e1364d4f))
* respect per-request timeout when retrying ([#470](https://github.com/workos/workos-kotlin/issues/470)) ([1ae326b](https://github.com/workos/workos-kotlin/commit/1ae326bb6b40a77f63296fa80440a11baa0c254b))
* **session:** accept ES256 access tokens and ignore unknown JWKS keys ([#472](https://github.com/workos/workos-kotlin/issues/472)) ([fe4fdc0](https://github.com/workos/workos-kotlin/commit/fe4fdc0836d990200559f2a80a5866646b6376fa))
* **session:** reject an access token that has no exp claim ([#474](https://github.com/workos/workos-kotlin/issues/474)) ([ee1700e](https://github.com/workos/workos-kotlin/commit/ee1700e964ef0a353b07c3eedbe24dd0c16710a4))


### Documentation

* Add the v8 migration guide and correct the 8.0.0 release notes ([#484](https://github.com/workos/workos-kotlin/issues/484)) ([ce9ab81](https://github.com/workos/workos-kotlin/commit/ce9ab81f504ed91ca556f28bdc904637046d0252))

* [#468](https://github.com/workos/workos-kotlin/pull/468) feat(generated)!: regenerate from spec (5 changes)

  **⚠️ Breaking**

  The [v8 migration guide](https://github.com/workos/workos-kotlin/blob/main/docs/V8_MIGRATION_GUIDE.md) shows how to update your code for each change.

  * **[directory_sync](https://workos.com/docs/reference/directory-sync)**:
    * Removed the `directoryId` parameter from `DirectorySync.listGroups`, `getGroup`, `listUsers` and `getUser`, and marked each function as deprecated
    * Added `listGroupsForDirectory`, `getGroupForDirectory`, `listUsersForDirectory` and `getUserForDirectory` with the signatures of 7.7.0
    * Changed the return type of `listUsers` and `getUser` from `DirectoryUser` to `DirectoryUserWithGroups`
    * A call of `listGroups` or `listUsers` with the directory as a positional argument continues to compile: the SDK then sends the directory identifier as the `before` cursor
  * **[audit_logs](https://workos.com/docs/reference/audit-logs)**:
    * Changed the type of `AuditLogEvent.occurredAt` from `OffsetDateTime` to `OffsetDateTime?`, and moved it after `context` in the constructor
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Changed the item type of `permissions` from `String` to `Any` in `agents.createBlueprint`, `agents.updateBlueprint` and their request models
  * **models**:
    * Changed `ErrorBodyWithCode`, `PatchGroupRoleAssignments` and `AuthenticationRadarRiskDetectedDataAction` from classes to type aliases

  **Features**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Added model `AgentBlueprintScopedPermission`
    * Added model `AgentBlueprintsCreateRequestPermission`
    * Added model `AgentBlueprintsUpdateRequestPermission`
    * Added `scoped_permissions` to `AgentBlueprint`
    * Changed access for `AgentBlueprint.permissions`
    * Changed access for `AgentBlueprintsCreateRequest.permissions`
    * Changed access for `AgentBlueprintsUpdateRequest.permissions`
    * Added enum `AgentBlueprintScopedPermissionInstanceTypes`
    * Added enum `AgentBlueprintsCreateRequestPermissionInstanceTypes`
    * Added enum `AgentBlueprintsUpdateRequestPermissionInstanceTypes`
  * **[audit_logs](https://workos.com/docs/reference/audit-logs)**:
    * Made `AuditLogEvent.occurred_at` optional
  * **[authorization](https://workos.com/docs/reference/fga)**:
    * Added model `PatchRoleAssignmentEntry`
    * Added model `PatchRoleAssignments`
    * Added model `RoleAssignmentUpdateOverlapErrorBody`
    * Added endpoint `PATCH /authorization/organization_memberships/{organization_membership_id}/role_assignments`
  * **[organization_membership](https://workos.com/docs/reference/authkit/organization-membership)**:
    * Added model `EntityNotFoundErrorBodyWithIdsList`
    * Added model `EntityNotFoundErrorBodyWithEntityId`
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Added model `IssuerTrustsCreateRequest`
    * Added model `IssuerTrustsUpdateRequest`
    * Added `invalid_issuer_metadata` to `ErrorBodyCode`
    * Added `invalid_issuer_url` to `ErrorBodyCode`
    * Added `issuer_already_trusted` to `ErrorBodyCode`
    * Added `not_claude_issuer` to `ErrorBodyCode`
    * Added `organization_already_has_trust` to `ErrorBodyCode`
    * Added `organization_has_idp_managed_ema` to `ErrorBodyCode`
    * Added `organization_without_verified_domain` to `ErrorBodyCode`
    * Added endpoint `POST /organizations/{organization_id}/issuer_trusts`
    * Added endpoint `PATCH /organizations/{organization_id}/issuer_trusts/{id}`
    * Added endpoint `DELETE /organizations/{organization_id}/issuer_trusts/{id}`
    * Added model `IssuerTrustList`
    * Added model `IssuerTrustListListMetadata`
    * Added service `OrganizationsIssuerTrusts`
  * **[events](https://workos.com/docs/reference/events)**:
    * Added model `IssuerTrust`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `radar_sms_challenge` to `ErrorBodyCode`
    * Added `entities_not_found` to `ErrorBodyCode`
    * Added `discovery_endpoint_tenant_not_allowed` to `ErrorBodyCode`
    * Added `cannot_remove_group_sourced_role` to `ErrorBodyCode`
    * Added `role_assignment_update_overlap` to `ErrorBodyCode`
  * **[radar](https://workos.com/docs/reference/radar)**:
    * Added model `RadarDetectionList`
    * Added model `RadarDetectionAllowedBy`
    * Added model `RadarDetectionEvidence`
    * Added model `RadarDetection`
    * Added model `RadarDetectionLocation`
    * Added enum `RadarDetectionListType`
    * Added enum `RadarDetectionListAction`
    * Added enum `RadarDetectionControl`
    * Added enum `RadarDetectionVerdict`
    * Added enum `RadarDetectionChallengeType`
    * Added enum `RadarDetectionAction`
    * Added enum `RadarDetectionAuthMethod`
    * Added endpoint `GET /radar/detections/{id}`
    * Added model `RadarSmsChallengeErrorBody`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added endpoint `DELETE /user_management/cors_origins/{id}`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `connection.saml_certificate_replaced` to `CreateWebhookEndpointEvents`
    * Added `connection.saml_certificate_replaced` to `UpdateWebhookEndpointEvents`
    * Added `issuer_trust.created` to `CreateWebhookEndpointEvents`
    * Added `issuer_trust.deleted` to `CreateWebhookEndpointEvents`
    * Added `issuer_trust.updated` to `CreateWebhookEndpointEvents`
    * Added `issuer_trust.created` to `UpdateWebhookEndpointEvents`
    * Added `issuer_trust.deleted` to `UpdateWebhookEndpointEvents`
    * Added `issuer_trust.updated` to `UpdateWebhookEndpointEvents`
    * Added endpoint `GET /webhook_endpoints/{id}`
    * Added `application.token_exchange_failed` to `CreateWebhookEndpointEvents`
    * Added `application.token_exchange_succeeded` to `CreateWebhookEndpointEvents`
    * Added `application.token_exchange_failed` to `UpdateWebhookEndpointEvents`
    * Added `application.token_exchange_succeeded` to `UpdateWebhookEndpointEvents`

  **Fixes**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Changed the type of `AgentBlueprintsCreateRequest.permissions`
    * Changed the type of `AgentBlueprintsUpdateRequest.permissions`
  * **[events](https://workos.com/docs/reference/events)**:
    * Updated model `EventSchema`
  * **[organization_membership](https://workos.com/docs/reference/authkit/organization-membership)**:
    * Changed errors for endpoint `POST /user_management/organization_memberships`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/authenticate`
    * Changed errors for endpoint `POST /user_management/users`

* [#471](https://github.com/workos/workos-kotlin/pull/471) feat(generated): regenerate from spec (6 changes)

  **Features**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Added endpoint `GET /agents/registrations`
  * **[organization_membership](https://workos.com/docs/reference/authkit/organization-membership)**:
    * Added model `InvalidOrganizationMembershipErrorBody`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added `organization_id` to `UserManagementLoginRequest`
    * Added endpoint `GET /user_management/users/identities/{provider}/{idp_id}`
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Added `invalid_organization_membership` to `ErrorBodyCode`
    * Added `radar_email_challenge` to `ErrorBodyCode`
  * **[radar](https://workos.com/docs/reference/radar)**:
    * Added model `RadarEmailChallengeErrorBody`

  **Fixes**
  * **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    * Changed errors for endpoint `POST /authkit/oauth2/complete`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/authenticate`

* [#477](https://github.com/workos/workos-kotlin/pull/477) feat(generated)!: regenerate from spec (14 changes)

  **⚠️ Breaking**

  The [v8 migration guide](https://github.com/workos/workos-kotlin/blob/main/docs/V8_MIGRATION_GUIDE.md) shows how to update your code for each change.

  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Removed the accessor `workos.pipesProvider` and the class `PipesProvider`
    * Moved its two functions to `workos.pipes`, with the names `listDataIntegrationConfigurations` and `updateDataIntegrationConfiguration`
    * Removed type alias `PipesProviderOwnership`: use `PipesOwnership`

  **Features**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Added model `ClaimViewResponseAgentClient`
    * Added model `ClaimViewResponseResource`
    * Added model `ClaimViewResponseAgentProfile`
    * Added `agent_client` to `ClaimViewResponse`
    * Added `resource` to `ClaimViewResponse`
    * Added `organization` to `ClaimViewResponse`
    * Added `agent_profiles` to `ClaimViewResponse`
    * Added enum `ClaimViewResponseAgentProfilePermissionsEnforcement`
    * Added `allowed_auth_methods` to `AgentBlueprint`
    * Added `allowed_auth_methods` to `AgentBlueprintsCreateRequest`
    * Added `allowed_auth_methods` to `AgentBlueprintsUpdateRequest`
    * Added `revoke_existing_grants` to `AgentBlueprintsUpdateRequest`
    * Added enum `AgentBlueprintAllowedAuthMethods`
    * Added enum `AgentBlueprintsCreateRequestAllowedAuthMethods`
    * Added enum `AgentBlueprintsUpdateRequestAllowedAuthMethods`
    * Changed access for `AgentBlueprintsCreateRequestPermission.instance_types`
    * Changed access for `AgentBlueprintsCreateRequestInvocableAs.instance_types`
    * Changed access for `AgentBlueprintsUpdateRequestPermission.instance_types`
    * Changed access for `AgentBlueprintsUpdateRequestInvocableAs.instance_types`
    * Added `anonymous` to `AgentInstanceType`
    * Added `anonymous` to `AgentBlueprintScopedPermissionInstanceTypes`
    * Added `anonymous` to `AgentBlueprintInvocableAsInstanceTypes`
    * Added `anonymous` to `AgentBlueprintsCreateRequestPermissionInstanceTypes`
    * Added `anonymous` to `AgentBlueprintsCreateRequestInvocableAsInstanceTypes`
    * Added `anonymous` to `AgentBlueprintsUpdateRequestPermissionInstanceTypes`
    * Added `anonymous` to `AgentBlueprintsUpdateRequestInvocableAsInstanceTypes`
    * Added `permissions_enforcement` to `AgentBlueprint`
    * Added `permissions_enforcement` to `AgentBlueprintsCreateRequest`
    * Added `permissions_enforcement` to `AgentBlueprintsUpdateRequest`
    * Added enum `AgentBlueprintPermissionsEnforcement`
    * Added enum `AgentBlueprintsCreateRequestPermissionsEnforcement`
    * Added enum `AgentBlueprintsUpdateRequestPermissionsEnforcement`
    * Added `application_grant_id` to `AgentTokenValidation`
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Added endpoint `GET /organizations/{organizationId}/data_integration_configurations`
    * Added endpoint `PUT /organizations/{organizationId}/data_integration_configurations/{slug}`
    * Added `auth_method_not_allowed` to `ErrorBodyCode`
    * Added `grant_revoked` to `ErrorBodyCode`
    * Added `protected_resource_in_use` to `ErrorBodyCode`
    * Added `duplicate_logout_uri` to `ErrorBodyCode`
    * Added `invalid_logout_uri` to `ErrorBodyCode`
    * Added `invalid_wildcard_logout_uri` to `ErrorBodyCode`
    * Added `default_redirect_uri_required` to `ErrorBodyCode`
    * Added `wildcard_default_redirect_uri_not_allowed` to `ErrorBodyCode`
  * **data_integrations**:
    * Added service `DataIntegrations`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `none` to `CustomProviderDefinitionAuthenticateVia`
    * Added `none` to `UpdateCustomProviderDefinitionAuthenticateVia`
    * Added `none` to `DataIntegrationCustomProviderAuthenticateVia`
  * **[protected_resources](https://workos.com/docs/reference/protected-resource)**:
    * Added endpoint `PUT /protected_resources/{id}/agent_blueprints/{agent_blueprint_id}`
    * Added endpoint `DELETE /protected_resources/{id}/agent_blueprints/{agent_blueprint_id}`
    * Added model `ProtectedResourcePermission`
    * Added model `ProtectedResourcePermissionList`
    * Added model `ProtectedResourcePermissionListListMetadata`
    * Added model `ProtectedResourcesCreateRequestPermission`
    * Added model `ProtectedResourcesLinkPermissionsRequest`
    * Added model `ProtectedResourcesLinkPermissionsRequestPermission`
    * Added model `ProtectedResourcesLinkPermissionRequest`
    * Added `permissions` to `ProtectedResourcesCreateRequest`
    * Added enum `ProtectedResourcePermissionKind`
    * Added enum `ProtectedResourcesCreateRequestPermissionKind`
    * Added enum `ProtectedResourcesLinkPermissionsRequestPermissionKind`
    * Added enum `ProtectedResourcesLinkPermissionRequestKind`
    * Added endpoint `GET /protected_resources/{id}/permissions`
    * Added endpoint `POST /protected_resources/{id}/permissions`
    * Added endpoint `PUT /protected_resources/{id}/permissions/{permission_slug}`
    * Added endpoint `DELETE /protected_resources/{id}/permissions/{permission_slug}`
    * Added model `ProtectedResourceList`
    * Added model `ProtectedResourceListListMetadata`
    * Added model `ProtectedResourcesCreateRequest`
    * Added model `ProtectedResourcesUpdateRequest`
    * Added enum `ProtectedResourcesCreateRequestKind`
    * Added service `ProtectedResources`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added model `InvalidLogoutUriErrorBody`
    * Added model `InvalidWildcardLogoutUriErrorBody`
    * Added model `LogoutUri`
    * Added model `LogoutUrisCreateRequest`
    * Added service `UserManagementLogoutUris`
    * Added model `DefaultRedirectUriRequiredErrorBody`
    * Added model `WildcardDefaultRedirectUriNotAllowedErrorBody`
    * Added model `UpdateRedirectUri`
    * Added endpoint `GET /user_management/redirect_uris/{id}`
    * Added endpoint `PATCH /user_management/redirect_uris/{id}`
  * **[vault](https://workos.com/docs/reference/vault)**:
    * Added model `DeleteVaultKeyResponse`
    * Added model `UpdateVaultKeyRequest`
    * Added model `UpdateVaultKeyResponse`
    * Added model `VaultKey`
    * Added model `VaultKeyListResponse`
    * Added model `VaultKeyMetadataRequest`
    * Added model `VaultKeyMetadataResponse`
    * Added model `VaultKeyRotation`
    * Added model `VaultKeySummary`
    * Added enum `VaultKeyProvider`
    * Added enum `VaultKeySummaryProvider`
    * Added endpoint `GET /vault/v1/keys`
    * Added endpoint `PUT /vault/v1/keys/metadata`
    * Added endpoint `GET /vault/v1/keys/{id}`
    * Added endpoint `PUT /vault/v1/keys/{id}`
    * Added endpoint `DELETE /vault/v1/keys/{id}`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `agent.identity.deleted` to `CreateWebhookEndpointEvents`
    * Added `agent.identity.merged` to `CreateWebhookEndpointEvents`
    * Added `agent.identity.deleted` to `UpdateWebhookEndpointEvents`
    * Added `agent.identity.merged` to `UpdateWebhookEndpointEvents`
    * Added `protected_resource.created` to `CreateWebhookEndpointEvents`
    * Added `protected_resource.deleted` to `CreateWebhookEndpointEvents`
    * Added `protected_resource.updated` to `CreateWebhookEndpointEvents`
    * Added `protected_resource.created` to `UpdateWebhookEndpointEvents`
    * Added `protected_resource.deleted` to `UpdateWebhookEndpointEvents`
    * Added `protected_resource.updated` to `UpdateWebhookEndpointEvents`

  **Fixes**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Changed the type of `ClaimViewResponse.user_code`
  * **[events](https://workos.com/docs/reference/events)**:
    * Updated model `EventSchema`
  * **[protected_resources](https://workos.com/docs/reference/protected-resource)**:
    * Changed errors for endpoint `DELETE /protected_resources/{id}`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Updated endpoint `GET /sso/authorize`
    * Updated endpoint `GET /sso/logout`
    * Updated endpoint `GET /sso/profile`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Updated model `AuthorizationCodeSessionAuthenticateRequest`
    * Updated model `RefreshTokenSessionAuthenticateRequest`
    * Updated model `DeviceCodeSessionAuthenticateRequest`
    * Updated endpoint `GET /sso/jwks/{clientId}`
    * Updated endpoint `GET /user_management/authorize`
    * Updated endpoint `POST /user_management/authorize/device`
    * Updated endpoint `GET /user_management/sessions/logout`

* [#478](https://github.com/workos/workos-kotlin/pull/478) feat(generated)!: regenerate from spec (2 changes)

  **⚠️ Breaking**

  The [v8 migration guide](https://github.com/workos/workos-kotlin/blob/main/docs/V8_MIGRATION_GUIDE.md) shows how to update your code for each change.

  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Changed the type of `WebhookEndpoint.secret` from `String` to `String?`
  * **[authorization](https://workos.com/docs/reference/fga)**:
    * Changed the return type of `removeOrganizationRolePermission` from `Unit` to `Role`
  * **[vault](https://workos.com/docs/reference/vault)**:
    * Changed the return type of `deleteKv` from `Unit` to `DeleteObjectResponse`

  **Features**
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Added `insufficient_scope` to `ErrorBodyCode`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added model `InsufficientScopeErrorBodyWithRequiredScope`
    * Made `WebhookEndpoint.secret` optional
    * Changed errors for endpoint `POST /webhook_endpoints`
    * Changed errors for endpoint `PATCH /webhook_endpoints/{id}`

* [#483](https://github.com/workos/workos-kotlin/pull/483) feat(generated)!: regenerate from spec (4 changes)

  **Features**
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Added `deprecated_events` to `ErrorBodyCode`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added model `DeprecatedEventsErrorBody`

  **Fixes**
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Changed errors for endpoint `POST /webhook_endpoints`
    * Changed errors for endpoint `PATCH /webhook_endpoints/{id}`

## [7.7.0](https://github.com/workos/workos-kotlin/compare/v7.6.0...v7.7.0) (2026-11-13)

### Bug Fixes

* **session:** Reject non-user access tokens in session cookies ([#460](https://github.com/workos/workos-kotlin/issues/460)) ([ff014b7](https://github.com/workos/workos-kotlin/commit/ff014b7ad9ca11b73f751c2c2253d267564f8d8e))

* [#462](https://github.com/workos/workos-kotlin/pull/462) feat(generated)!: regenerate from spec (2 changes)

  **⚠️ Breaking**
  * **[directory_sync](https://workos.com/docs/reference/directory-sync)**:
    * Added parameter `Directories.find.directoryId`
    * Added parameter `Directories.find.groupId`
    * Removed parameter `Directories.find.id`
    * Changed path for endpoint `GET /directories/{directoryId}/groups/{groupId}`
    * Changed server default for parameter `DirectoryGroups.list`
    * Changed server default for parameter `DirectoryGroups.find`
    * Changed server default for parameter `DirectoryUsers.list`
    * Changed server default for parameter `DirectoryUsers.find`

  **Features**
  * **[directory_sync](https://workos.com/docs/reference/directory-sync)**:
    * Added endpoint `GET /directories/{id}`
    * Added endpoint `GET /directories/{directoryId}/groups`
    * Added endpoint `GET /directories/{directoryId}/users`
    * Added endpoint `GET /directories/{directoryId}/users/{userId}`
  * **[multi_factor_auth](https://workos.com/docs/reference/authkit/mfa)**:
    * Added model `TooManyFailedVerificationAttemptsErrorBodyWithRetryAfter`
    * Changed errors for endpoint `POST /auth/challenges/{id}/verify`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `config` to `CreateOrganizationConnectedAccount`
    * Added `metadata` to `CreateOrganizationConnectedAccount`
    * Added `config` to `OrganizationConnectedAccount`
    * Added `config` to `CreateConnectedAccount`
    * Added `metadata` to `CreateConnectedAccount`
    * Added `config` to `ConnectedAccountInput`
    * Added `too_many_failed_verification_attempts` to `ErrorBodyCode`
    * Added `ip_address_required` to `ErrorBodyCode`
    * Added enum `PipesProviderOwnership`
    * Added parameter `PipesProvider.listForOrganization.ownership`
    * Changed errors for endpoint `GET /organizations/{organizationId}/data_integration_configurations`
    * Added parameter `PipesProvider.configure.ownership`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added `radar_detection_id` to `PolicyDeniedErrorBody`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `feature_flags.flag.created` to `CreateWebhookEndpointEvents`
    * Added `feature_flags.flag.updated` to `CreateWebhookEndpointEvents`
    * Added `feature_flags.flag.deleted` to `CreateWebhookEndpointEvents`
    * Added `feature_flags.flag_rule.created` to `CreateWebhookEndpointEvents`
    * Added `feature_flags.flag_rule.updated` to `CreateWebhookEndpointEvents`
    * Added `feature_flags.flag_target.created` to `CreateWebhookEndpointEvents`
    * Added `feature_flags.flag_rule.deleted` to `CreateWebhookEndpointEvents`
    * Added `feature_flags.flag_target.deleted` to `CreateWebhookEndpointEvents`
    * Added `feature_flags.flag.created` to `UpdateWebhookEndpointEvents`
    * Added `feature_flags.flag.updated` to `UpdateWebhookEndpointEvents`
    * Added `feature_flags.flag.deleted` to `UpdateWebhookEndpointEvents`
    * Added `feature_flags.flag_rule.created` to `UpdateWebhookEndpointEvents`
    * Added `feature_flags.flag_rule.updated` to `UpdateWebhookEndpointEvents`
    * Added `feature_flags.flag_target.created` to `UpdateWebhookEndpointEvents`
    * Added `feature_flags.flag_rule.deleted` to `UpdateWebhookEndpointEvents`
    * Added `feature_flags.flag_target.deleted` to `UpdateWebhookEndpointEvents`

  **Fixes**
  * **[directory_sync](https://workos.com/docs/reference/directory-sync)**:
    * Changed response of `Directories.find` from `Directory` to `DirectoryGroup`
    * Updated endpoint `GET /directory_groups`
    * Updated endpoint `GET /directory_groups/{id}`
    * Updated endpoint `GET /directory_users`
    * Updated endpoint `GET /directory_users/{id}`
  * **[events](https://workos.com/docs/reference/events)**:
    * Updated model `EventSchema`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Removed `policy_denied` from `ErrorBodyCode`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/users`
    * Changed errors for endpoint `POST /user_management/magic_auth`
    * Changed errors for endpoint `POST /user_management/authenticate`

* [#463](https://github.com/workos/workos-kotlin/pull/463) feat(generated): regenerate from spec (1 change)

  **Features**
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Added enum `ConnectionsState`
    * Added parameter `Connections.list.state`

## [7.6.0](https://github.com/workos/workos-kotlin/compare/v7.5.0...v7.6.0) (2026-11-04)

* [#458](https://github.com/workos/workos-kotlin/pull/458) feat(generated)!: regenerate from spec (6 changes)

  **⚠️ Breaking**
  * **[groups](https://workos.com/docs/reference/groups)**:
    * Removed model `ReplaceGroupMemberships`
    * Removed endpoint `PUT /organizations/{organizationId}/groups/{groupId}/organization-memberships`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Removed model `ConnectedAccountWriteResponse`
    * Removed model `ConnectedAccountWriteResponseWarning`
    * Removed enum `ConnectedAccountWriteResponseConnectionRole`
    * Removed enum `ConnectedAccountWriteResponseAuthMethod`
    * Removed enum `ConnectedAccountWriteResponseState`
    * Removed model `ReauthorizeDataIntegrationsUpsertApiKeyRequest`
    * Removed model `DataIntegrationsUpsertApiKeyRequest2`
    * Removed model `AddDataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Removed model `ReauthorizeDataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Removed model `ReauthorizeDataIntegrationsUpsertClientCredentialsRequest`
    * Removed model `DataIntegrationsUpsertClientCredentialsRequest2`
    * Removed enum `ReauthorizeDataIntegrationsUpsertApiKeyRequestConnectionOwner`
    * Removed enum `DataIntegrationsUpsertApiKeyRequest2ConnectionOwner`
    * Removed enum `AddDataIntegrationsGetDataIntegrationAuthorizeUrlRequestConnectionOwner`
    * Removed enum `ReauthorizeDataIntegrationsGetDataIntegrationAuthorizeUrlRequestConnectionOwner`
    * Removed enum `ReauthorizeDataIntegrationsUpsertClientCredentialsRequestConnectionOwner`
    * Removed enum `DataIntegrationsUpsertClientCredentialsRequest2ConnectionOwner`

  **Features**
  * **[admin_portal](https://workos.com/docs/reference/admin-portal)**:
    * Added `action_denied` to `ErrorBodyCode`
    * Added `group_membership_update_overlap` to `ErrorBodyCode`
  * **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    * Added `cors_origins` to Connect models
  * **[events](https://workos.com/docs/reference/events)**:
    * Changed parameter `Events.list.range_start`
    * Changed parameter `Events.list.range_end`
  * **[groups](https://workos.com/docs/reference/groups)**:
    * Added model `PatchGroupMemberships`
    * Added endpoint `PATCH /organizations/{organizationId}/groups/{groupId}/organization-memberships`
    * Added model `ReplaceGroupMemberships`
    * Added endpoint `PUT /organizations/{organizationId}/groups/{groupId}/organization-memberships`
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Changed errors for endpoint `POST /organizations/{organization_id}/it_contacts/{contact_id}/invite`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added model `DataIntegrationFinishConnectionResponse`
    * Added model `DataIntegrationsFinishConnectionRequest`
    * Added model `DataIntegrationsFinishConnectionError400`
    * Added model `DataIntegrationsFinishConnectionError4002`
    * Added model `DataIntegrationsFinishConnectionError403`
    * Added model `DataIntegrationsGetDataIntegrationAuthorizeUrlError4002`
    * Added `completion` to `DataIntegrationAuthorizeUrlResponse`
    * Added `code_challenge` to `DataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added `code_challenge_method` to `DataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added `code` to `DataIntegrationsGetDataIntegrationAuthorizeUrlError400`
    * Added enum `DataIntegrationsFinishConnectionError400Code`
    * Added enum `DataIntegrationsGetDataIntegrationAuthorizeUrlError400Code`
    * Added endpoint `POST /data-integrations/finish`
    * Added model `ConnectedAccountWarning`
    * Added model `DataIntegrationsListResponseDataConnectedAccountWarning`
    * Added `warnings` to `ConnectedAccount`
    * Added `warnings` to `DataIntegrationsListResponseDataConnectedAccount`
    * Added `connection_intent` to `DataIntegrationsUpsertApiKeyRequest`
    * Added `connected_account_id` to `DataIntegrationsUpsertApiKeyRequest`
    * Added `connection_intent` to `DataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added `connected_account_id` to `DataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added `connection_intent` to `DataIntegrationsUpsertClientCredentialsRequest`
    * Added `connected_account_id` to `DataIntegrationsUpsertClientCredentialsRequest`
    * Added enum `DataIntegrationsGetDataIntegrationAuthorizeUrlRequestConnectionIntent`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added model `SendVerificationEmail`
    * Added `locale` to `CreateMagicCodeAndReturn`
    * Added `locale` to `CreatePasswordResetToken`
    * Added `locale` to `SendEmailChange`
    * Added enum `CreateMagicCodeAndReturnLocale`
    * Added enum `SendVerificationEmailLocale`
    * Added enum `CreatePasswordResetTokenLocale`
    * Added enum `SendEmailChangeLocale`
  * **[widgets](https://workos.com/docs/reference/widgets)**:
    * Added `widgets:user-api-keys:manage-self` to `WidgetSessionTokenScopes`
    * Added `widgets:user-api-keys:manage-all` to `WidgetSessionTokenScopes`

  **Fixes**
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Changed errors for endpoint `POST /organizations/{organization_id}/it_contacts/{contact_id}/invite`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Changed the type of `DataIntegrationsGetDataIntegrationAuthorizeUrlError400.message`
    * Changed errors for endpoint `POST /data-integrations/{slug}/authorize`
    * Changed response of `Pipes.createApiKeyConnection` from `ConnectedAccountWriteResponse` to `ConnectedAccount`
    * Changed response of `Pipes.upsertApiKey` from `ConnectedAccountWriteResponse` to `ConnectedAccount`
    * Changed response of `Pipes.createClientCredentialsConnection` from `ConnectedAccountWriteResponse` to `ConnectedAccount`
    * Changed response of `Pipes.upsertClientCredentials` from `ConnectedAccountWriteResponse` to `ConnectedAccount`
    * Changed response of `OrganizationsDataProviders.createOrganizationDataInstallation` from `ConnectedAccountWriteResponse` to `ConnectedAccount`
    * Changed response of `OrganizationsDataProviders.updateOrganizationDataInstallation` from `ConnectedAccountWriteResponse` to `ConnectedAccount`
    * Changed response of `UserManagementDataProviders.createUserDataInstallation` from `ConnectedAccountWriteResponse` to `ConnectedAccount`
    * Changed response of `UserManagementDataProviders.updateUserDataInstallation` from `ConnectedAccountWriteResponse` to `ConnectedAccount`
    * Changed request body for `Pipes.upsertApiKey`
    * Changed request body for `Pipes.getDataIntegrationAuthorizeUrl`
    * Changed request body for `Pipes.upsertClientCredentials`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Changed errors for endpoint `POST /sso/logout/authorize`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/authenticate`
    * Changed request body for `UserManagementUsers.sendVerificationEmail`
    * Changed errors for endpoint `POST /user_management/users/{id}/email_verification/send`
    * Changed errors for endpoint `POST /user_management/invitations`
    * Changed errors for endpoint `POST /user_management/invitations/{id}/resend`
    * Changed errors for endpoint `POST /user_management/waitlist_entries/{id}/approve`

## [7.5.0](https://github.com/workos/workos-kotlin/compare/v7.4.0...v7.5.0) (2026-10-19)

### Bug Fixes

* **deps:** update minor and patch updates ([#452](https://github.com/workos/workos-kotlin/issues/452)) ([133a17c](https://github.com/workos/workos-kotlin/commit/133a17c2f267523e08f2a2414094222e59fdcea0))

* [#446](https://github.com/workos/workos-kotlin/pull/446) feat(generated): regenerate from spec

  **Features**
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added model `UserRoleAssignmentSourceGroup`
    * Added `group` to `UserRoleAssignmentSource`

* [#450](https://github.com/workos/workos-kotlin/pull/450) feat(generated)!: regenerate from spec (9 changes)

  **⚠️ Breaking**
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Removed model `AddDataIntegrationsUpsertApiKeyRequest`
    * Removed model `AddDataIntegrationsUpsertClientCredentialsRequest`
    * Removed enum `AddDataIntegrationsUpsertApiKeyRequestConnectionOwner`
    * Removed enum `AddDataIntegrationsUpsertClientCredentialsRequestConnectionOwner`

  **Features**
  * **[admin_portal](https://workos.com/docs/reference/admin-portal)**:
    * Added model `RevokeLink`
    * Added `external_user_id` to `GenerateLink`
    * Added endpoint `POST /portal/revoke_link`
    * Changed errors for endpoint `POST /portal/generate_link`
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Added model `AgentBlueprintInvocableAs`
    * Added model `AgentBlueprintsCreateRequestInvocableAs`
    * Added model `AgentBlueprintsUpdateRequestInvocableAs`
    * Added `invocable_as` to `AgentBlueprint`
    * Added `invocable_as` to `AgentBlueprintsCreateRequest`
    * Added `invocable_as` to `AgentBlueprintsUpdateRequest`
    * Added enum `AgentBlueprintInvocableAsInstanceTypes`
    * Added enum `AgentBlueprintsCreateRequestInvocableAsInstanceTypes`
    * Added enum `AgentBlueprintsUpdateRequestInvocableAsInstanceTypes`
  * **[audit_logs](https://workos.com/docs/reference/audit-logs)**:
    * Changed errors for endpoint `GET /audit_logs/actions`
    * Changed errors for endpoint `GET /audit_logs/actions/{actionName}/schemas`
    * Changed errors for endpoint `POST /audit_logs/actions/{actionName}/schemas`
    * Changed errors for endpoint `POST /audit_logs/events`
    * Changed errors for endpoint `POST /audit_logs/exports`
    * Changed errors for endpoint `GET /audit_logs/exports/{auditLogExportId}`
  * **[authorization](https://workos.com/docs/reference/fga)**:
    * Changed errors for endpoint `GET /authorization/organization_memberships/{organization_membership_id}/role_assignments`
    * Changed errors for endpoint `POST /authorization/groups/{group_id}/role_assignments`
    * Changed errors for endpoint `PUT /authorization/groups/{group_id}/role_assignments`
    * Changed errors for endpoint `GET /authorization/groups/{group_id}/role_assignments/{role_assignment_id}`
    * Changed errors for endpoint `POST /authorization/organization_memberships/{organization_membership_id}/check`
    * Changed errors for endpoint `GET /authorization/organization_memberships/{organization_membership_id}/resources`
    * Changed errors for endpoint `GET /authorization/organization_memberships/{organization_membership_id}/resources/{resource_id}/permissions`
    * Changed errors for endpoint `GET /authorization/organization_memberships/{organization_membership_id}/resources/{resource_type_slug}/{external_id}/permissions`
    * Changed errors for endpoint `POST /authorization/organization_memberships/{organization_membership_id}/role_assignments`
    * Changed errors for endpoint `GET /authorization/organizations/{organization_id}/resources/{resource_type_slug}/{external_id}`
    * Changed errors for endpoint `PATCH /authorization/organizations/{organization_id}/resources/{resource_type_slug}/{external_id}`
    * Changed errors for endpoint `GET /authorization/organizations/{organization_id}/resources/{resource_type_slug}/{external_id}/organization_memberships`
    * Changed errors for endpoint `GET /authorization/organizations/{organization_id}/resources/{resource_type_slug}/{external_id}/role_assignments`
    * Changed errors for endpoint `GET /authorization/resources`
    * Changed errors for endpoint `POST /authorization/resources`
    * Changed errors for endpoint `GET /authorization/resources/{resource_id}`
    * Changed errors for endpoint `PATCH /authorization/resources/{resource_id}`
    * Changed errors for endpoint `GET /authorization/resources/{resource_id}/organization_memberships`
    * Changed errors for endpoint `GET /authorization/resources/{resource_id}/role_assignments`
  * **[directory_sync](https://workos.com/docs/reference/directory-sync)**:
    * Added model `DirectorySyncResponse`
    * Added model `DirectorySyncRateLimitError`
    * Added endpoint `POST /directories/{id}/sync`
  * **[feature_flags](https://workos.com/docs/reference/feature-flags)**:
    * Changed errors for endpoint `PUT /feature-flags/{slug}/disable`
    * Changed errors for endpoint `PUT /feature-flags/{slug}/enable`
  * **[organization_membership](https://workos.com/docs/reference/authkit/organization-membership)**:
    * Changed errors for endpoint `DELETE /user_management/organization_memberships/{id}`
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Changed errors for endpoint `GET /organizations/{id}/audit_logs_retention`
    * Changed errors for endpoint `PUT /organizations/{id}/audit_logs_retention`
    * Changed errors for endpoint `POST /organizations/{organization_id}/it_contacts/{contact_id}/invite`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `established_by_user_id` to `ConnectedAccountWriteResponse`
    * Added `state_reason` to `ConnectedAccountWriteResponse`
    * Added `established_by_user_id` to `ConnectedAccount`
    * Added `state_reason` to `ConnectedAccount`
    * Added `established_by_user_id` to `DataIntegrationsListResponseDataConnectedAccount`
    * Added `state_reason` to `DataIntegrationsListResponseDataConnectedAccount`
    * Changed idempotency-key contract for endpoint `POST /data-integrations/{slug}/api-key`
    * Changed idempotency-key contract for endpoint `POST /data-integrations/{slug}/client-credentials`
    * Changed idempotency-key contract for endpoint `POST /organizations/{organization_id}/connected_accounts/{slug}`
    * Changed idempotency-key contract for endpoint `POST /user_management/users/{user_id}/connected_accounts/{slug}`
    * Added model `ConnectedAccountWriteResponse`
    * Added model `ConnectedAccountWriteResponseWarning`
    * Added `account_display_name` to `CreateOrganizationConnectedAccount`
    * Added `account_identifier` to `CreateOrganizationConnectedAccount`
    * Added `account_display_name` to `OrganizationConnectedAccount`
    * Added `account_identifier` to `OrganizationConnectedAccount`
    * Added `account_display_name` to `CreateConnectedAccount`
    * Added `account_identifier` to `CreateConnectedAccount`
    * Added `account_display_name` to `ConnectedAccountInput`
    * Added `account_identifier` to `ConnectedAccountInput`
    * Added `account_display_name` to `DataIntegrationsCreateApiKeyConnectionRequest`
    * Added `account_identifier` to `DataIntegrationsCreateApiKeyConnectionRequest`
    * Added `account_display_name` to `DataIntegrationsUpsertApiKeyRequest`
    * Added `account_identifier` to `DataIntegrationsUpsertApiKeyRequest`
    * Added `account_display_name` to `ReauthorizeDataIntegrationsUpsertApiKeyRequest`
    * Added `account_identifier` to `ReauthorizeDataIntegrationsUpsertApiKeyRequest`
    * Added `account_display_name` to `DataIntegrationsUpsertApiKeyRequest2`
    * Added `account_identifier` to `DataIntegrationsUpsertApiKeyRequest2`
    * Added `account_display_name` to `DataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added `account_display_name` to `AddDataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added `account_display_name` to `ReauthorizeDataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added `account_display_name` to `DataIntegrationsCreateClientCredentialsConnectionRequest`
    * Added `account_identifier` to `DataIntegrationsCreateClientCredentialsConnectionRequest`
    * Added `account_display_name` to `DataIntegrationsUpsertClientCredentialsRequest`
    * Added `account_identifier` to `DataIntegrationsUpsertClientCredentialsRequest`
    * Added `account_display_name` to `ReauthorizeDataIntegrationsUpsertClientCredentialsRequest`
    * Added `account_identifier` to `ReauthorizeDataIntegrationsUpsertClientCredentialsRequest`
    * Added `account_display_name` to `DataIntegrationsUpsertClientCredentialsRequest2`
    * Added `account_identifier` to `DataIntegrationsUpsertClientCredentialsRequest2`
    * Added enum `ConnectedAccountWriteResponseConnectionRole`
    * Added enum `ConnectedAccountWriteResponseAuthMethod`
    * Added enum `ConnectedAccountWriteResponseState`
    * Changed errors for endpoint `POST /data-integrations/{slug}/api-key`
    * Changed errors for endpoint `POST /data-integrations/{slug}/authorize`
    * Changed errors for endpoint `POST /data-integrations/{slug}/client-credentials`
    * Added model `AddDataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added model `ReauthorizeDataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added enum `AddDataIntegrationsGetDataIntegrationAuthorizeUrlRequestConnectionOwner`
    * Added enum `ReauthorizeDataIntegrationsGetDataIntegrationAuthorizeUrlRequestConnectionOwner`
    * Added model `DataIntegrationsCreateApiKeyConnectionRequest`
    * Added model `DataIntegrationsCreateClientCredentialsConnectionRequest`
    * Added enum `DataIntegrationsCreateApiKeyConnectionRequestConnectionOwner`
    * Added enum `DataIntegrationsCreateClientCredentialsConnectionRequestConnectionOwner`
    * Added endpoint `POST /data-integrations/{slug}/api-key`
    * Added endpoint `POST /data-integrations/{slug}/client-credentials`
    * Added `config` to `DataIntegrationVendedCredential`
    * Added model `DataIntegrationVendedCredential`
    * Added model `CreateOrganizationConnectedAccount`
    * Added model `CreateConnectedAccount`
    * Added model `AddDataIntegrationsUpsertApiKeyRequest`
    * Added model `ReauthorizeDataIntegrationsUpsertApiKeyRequest`
    * Added model `DataIntegrationsUpsertApiKeyRequest2`
    * Added model `AddDataIntegrationsUpsertClientCredentialsRequest`
    * Added model `ReauthorizeDataIntegrationsUpsertClientCredentialsRequest`
    * Added model `DataIntegrationsUpsertClientCredentialsRequest2`
    * Added enum `CreateOrganizationConnectedAccountState`
    * Added enum `CreateConnectedAccountState`
    * Added enum `AddDataIntegrationsUpsertApiKeyRequestConnectionOwner`
    * Added enum `ReauthorizeDataIntegrationsUpsertApiKeyRequestConnectionOwner`
    * Added enum `DataIntegrationsUpsertApiKeyRequest2ConnectionOwner`
    * Added enum `AddDataIntegrationsUpsertClientCredentialsRequestConnectionOwner`
    * Added enum `ReauthorizeDataIntegrationsUpsertClientCredentialsRequestConnectionOwner`
    * Added enum `DataIntegrationsUpsertClientCredentialsRequest2ConnectionOwner`
    * Added parameter `OrganizationsDataProviders.updateOrganizationDataInstallation.connection_intent`
    * Added parameter `UserManagementDataProviders.updateUserDataInstallation.connection_intent`
    * Added model `OrganizationConnectedAccount`
    * Added enum `OrganizationConnectedAccountState`
  * **[radar](https://workos.com/docs/reference/radar)**:
    * Changed errors for endpoint `POST /radar/attempts`
    * Changed errors for endpoint `PUT /radar/attempts/{id}`
    * Changed errors for endpoint `POST /radar/lists/{type}/{action}`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Added `code_verifier` to `TokenQuery`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/invitations`
    * Changed errors for endpoint `POST /user_management/invitations/{id}/resend`
    * Changed errors for endpoint `POST /user_management/waitlist_entries/{id}/approve`
    * Changed errors for endpoint `PUT /user_management/users/{id}`

  **Fixes**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Changed errors for endpoint `POST /agents/blueprints/{agent_blueprint_id}/tokens`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Changed response of `Pipes.createApiKeyConnection` from `ConnectedAccount` to `ConnectedAccountWriteResponse`
    * Changed response of `Pipes.upsertApiKey` from `ConnectedAccount` to `ConnectedAccountWriteResponse`
    * Changed response of `Pipes.createClientCredentialsConnection` from `ConnectedAccount` to `ConnectedAccountWriteResponse`
    * Changed response of `Pipes.upsertClientCredentials` from `ConnectedAccount` to `ConnectedAccountWriteResponse`
    * Changed response of `OrganizationsDataProviders.createOrganizationDataInstallation` from `ConnectedAccount` to `ConnectedAccountWriteResponse`
    * Changed response of `OrganizationsDataProviders.updateOrganizationDataInstallation` from `ConnectedAccount` to `ConnectedAccountWriteResponse`
    * Changed response of `UserManagementDataProviders.createUserDataInstallation` from `ConnectedAccount` to `ConnectedAccountWriteResponse`
    * Changed response of `UserManagementDataProviders.updateUserDataInstallation` from `ConnectedAccount` to `ConnectedAccountWriteResponse`
    * Changed errors for endpoint `POST /organizations/{organization_id}/connected_accounts/{slug}`
    * Changed errors for endpoint `POST /user_management/users/{user_id}/connected_accounts/{slug}`
    * Changed errors for endpoint `PUT /data-integrations/{slug}/api-key`
    * Changed request body for `Pipes.getDataIntegrationAuthorizeUrl`
    * Changed errors for endpoint `POST /data-integrations/{slug}/authorize`
    * Changed errors for endpoint `PUT /data-integrations/{slug}/client-credentials`
    * Changed request body for `Pipes.upsertApiKey`
    * Changed request body for `Pipes.upsertClientCredentials`
    * Changed the type of `DataIntegrationCredentialsResponse.credential`
    * Removed `connected_account_id` from `DataIntegrationsUpsertApiKeyRequest`
    * Removed `connected_account_id` from `DataIntegrationsUpsertClientCredentialsRequest`
    * Changed request body of `OrganizationsDataProviders.createOrganizationDataInstallation` from `OrganizationConnectedAccount` to `CreateOrganizationConnectedAccount`
    * Changed request body of `UserManagementDataProviders.createUserDataInstallation` from `ConnectedAccountInput` to `CreateConnectedAccount`
    * Changed request body of `OrganizationsDataProviders.createOrganizationDataInstallation` from `ConnectedAccountInput` to `OrganizationConnectedAccount`
    * Changed request body of `OrganizationsDataProviders.updateOrganizationDataInstallation` from `ConnectedAccountInput` to `OrganizationConnectedAccount`
    * Changed errors for endpoint `PUT /organizations/{organization_id}/connected_accounts/{slug}`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Changed errors for endpoint `POST /connections`
    * Changed errors for endpoint `POST /connections/{connectionId}/saml_sp_signing_cert`

* [#453](https://github.com/workos/workos-kotlin/pull/453) feat(generated)!: regenerate from spec (3 changes)

  **Features**
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/users`
    * Changed errors for endpoint `POST /user_management/magic_auth`

  **Fixes**
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/authenticate`

* [#455](https://github.com/workos/workos-kotlin/pull/455) fix(generated): regenerate from spec

  **Features**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Added `revoked_at` to `AgentRegistration`
    * Added endpoint `POST /agents/registrations/{id}/revoke`

## [7.4.0](https://github.com/workos/workos-kotlin/compare/v7.3.0...v7.4.0) (2026-09-18)

### Features

* Add optional issuers check to session authentication ([#433](https://github.com/workos/workos-kotlin/issues/433)) ([253da76](https://github.com/workos/workos-kotlin/commit/253da76028dfa8e610e985ee4aab4f2297308e4d))


### Bug Fixes

* **deps:** update minor and patch updates ([#443](https://github.com/workos/workos-kotlin/issues/443)) ([919891d](https://github.com/workos/workos-kotlin/commit/919891d865207acd4fc38cdacfe6f59e40fe0197))
* **http:** Prevent dot segments from retargeting requests ([#435](https://github.com/workos/workos-kotlin/issues/435)) ([e9323b4](https://github.com/workos/workos-kotlin/commit/e9323b49cb71b15e365e6f3d1d3a62cf8903b895))
* **http:** Redact sensitive query values in 404 errors ([#436](https://github.com/workos/workos-kotlin/issues/436)) ([67dbb81](https://github.com/workos/workos-kotlin/commit/67dbb81504d1ec3dc3387fd77efc5f7e95a4f84a))
* **session:** Refresh sealed identity from response ([#434](https://github.com/workos/workos-kotlin/issues/434)) ([d9bdf49](https://github.com/workos/workos-kotlin/commit/d9bdf493633baf15120c6855c49716bb07654370))
* **session:** Reject malformed seal encodings ([#437](https://github.com/workos/workos-kotlin/issues/437)) ([8c900bf](https://github.com/workos/workos-kotlin/commit/8c900bf77cd741836683ffd91783e98f666e17f4))
* **session:** Validate Iron token password ID ([#440](https://github.com/workos/workos-kotlin/issues/440)) ([a272cb5](https://github.com/workos/workos-kotlin/commit/a272cb5bec30d62563eb0c8c39c727432bc1b2dc))

* [#431](https://github.com/workos/workos-kotlin/pull/431) fix(generated): regenerate from spec

  **Features**
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `connected_account_id` to `DataIntegrationsVendCredentialsRequest`
    * Added `connected_account_id` to `DataIntegrationsGetUserTokenRequest`
    * Added parameter `UserManagementDataProviders.getUserDataInstallation.connected_account_id`
    * Changed errors for endpoint `GET /user_management/users/{user_id}/connected_accounts/{slug}`
    * Added parameter `UserManagementDataProviders.updateUserDataInstallation.connected_account_id`
    * Changed errors for endpoint `PUT /user_management/users/{user_id}/connected_accounts/{slug}`
    * Added parameter `UserManagementDataProviders.deleteUserDataInstallation.connected_account_id`
    * Changed errors for endpoint `DELETE /user_management/users/{user_id}/connected_accounts/{slug}`
    * Added `connected_accounts` to `DataIntegrationsListResponseData`
    * Changed errors for endpoint `PUT /data-integrations/{slug}`
    * Changed errors for endpoint `PUT /data-integrations/{slug}/api-key`
    * Changed errors for endpoint `PUT /data-integrations/{slug}/client-credentials`
    * Changed errors for endpoint `POST /data-integrations/{slug}/credentials`
    * Changed errors for endpoint `POST /data-integrations/{provider}/token`

* [#439](https://github.com/workos/workos-kotlin/pull/439) fix(generated): regenerate from spec

    **Fixes**
    * **[sso](https://workos.com/docs/reference/sso)**:
      * remove incorrect parameter from getProfileAndToken.

* [#441](https://github.com/workos/workos-kotlin/pull/441) feat(generated): regenerate from spec (4 changes)

  **Features**
  * **[admin_portal](https://workos.com/docs/reference/admin-portal)**:
    * Changed the format of `PortalLinkResponse.link`
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Added parameter `AgentsSessions.list.organization_id`
    * Changed the format of `ClaimViewResponse.user_code`
    * Changed the format of `AgentAdminValidateCredentialRequest.credential`
  * **[api_keys](https://workos.com/docs/reference/authkit/api-keys)**:
    * Changed the format of `ValidateApiKey.value`
    * Changed the format of `OrganizationApiKeyWithValue.value`
    * Changed the format of `UserApiKeyWithValue.value`
  * **[multi_factor_auth](https://workos.com/docs/reference/authkit/mfa)**:
    * Changed the format of `AuthenticationChallenge.code`
    * Changed the format of `AuthenticationFactorEnrolledTotp.secret`
    * Changed the format of `AuthenticationFactorEnrolledTotp.qr_code`
    * Changed the format of `AuthenticationFactorEnrolledTotp.uri`
    * Changed the format of `AuthenticationChallengesVerifyRequest.code`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `supports_multiple_connections` to `DataIntegrationsVendCredentialsRequest`
    * Added `supports_multiple_connections` to `DataIntegrationsGetUserTokenRequest`
    * Added parameter `UserManagementDataProviders.getUserDataInstallation.supports_multiple_connections`
    * Added parameter `UserManagementDataProviders.updateUserDataInstallation.supports_multiple_connections`
    * Added parameter `UserManagementDataProviders.deleteUserDataInstallation.supports_multiple_connections`
    * Added parameter `UserManagementDataProviders.getUserDataIntegrations.supports_multiple_connections`
    * Added enum `PipesOwnership`
    * Added `user` to `CreateDataIntegrationOwnership`
    * Added `user` to `DataIntegrationOwnership`
    * Added endpoint `GET /data-integrations/{slug}/organization`
    * Added endpoint `PUT /data-integrations/{slug}/organization`
    * Added endpoint `DELETE /data-integrations/{slug}/organization`
    * Added parameter `Pipes.listDataIntegrations.ownership`
    * Changed errors for endpoint `GET /data-integrations`
    * Changed errors for endpoint `PUT /user_management/users/{user_id}/connected_accounts/{slug}`
    * Changed errors for endpoint `DELETE /user_management/users/{user_id}/connected_accounts/{slug}`
    * Changed the format of `DataIntegrationCredentialsResponseCredential.value`
    * Added `connection_owner` to `DataIntegrationsUpsertApiKeyRequest`
    * Added `connection_owner` to `DataIntegrationsUpsertClientCredentialsRequest`
    * Added enum `DataIntegrationsUpsertApiKeyRequestConnectionOwner`
    * Added enum `DataIntegrationsUpsertClientCredentialsRequestConnectionOwner`
    * Added model `AccountSelectionRequiredError`
    * Added `connected_account_id` to `DataIntegrationsUpsertApiKeyRequest`
    * Added `connected_account_id` to `DataIntegrationsUpsertClientCredentialsRequest`
    * Added `ownership` to `CreateDataIntegration`
    * Added `ownership` to `DataIntegration`
    * Added `connection_owner` to `DataIntegrationsVendCredentialsRequest`
    * Added `connection_owner` to `DataIntegrationsGetUserTokenRequest`
    * Added enum `CreateDataIntegrationOwnership`
    * Added enum `DataIntegrationOwnership`
    * Added enum `DataIntegrationsVendCredentialsRequestConnectionOwner`
    * Added enum `DataIntegrationsGetUserTokenRequestConnectionOwner`
    * Changed errors for endpoint `POST /data-integrations/{slug}/credentials`
    * Changed errors for endpoint `POST /data-integrations/{provider}/token`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Changed the format of `CreateConnectionKeyPair.key`
    * Changed the format of `TokenQuery.code`
    * Changed the format of `SSOLogoutAuthorizeResponse.logout_url`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added model `CreateAuthkitOAuthResource`
    * Added model `AuthkitOAuthResource`
    * Added service `UserManagementAuthkitOAuthResources`
    * Changed the format of `DeviceAuthorizationResponse.verification_uri_complete`
    * Changed the format of `VerifyEmailAddress.code`
    * Changed the format of `ConfirmEmailChange.code`
    * Changed the format of `MagicAuth.code`
    * Changed the format of `UserInvite.accept_invitation_url`
    * Changed the format of `EmailVerification.code`
    * Changed the format of `PasswordReset.password_reset_url`
    * Changed the format of `AuthenticateResponse.authkit_authorization_code`
    * Changed the format of `DeviceAuthorizationResponse.device_code`
    * Changed the format of `DeviceAuthorizationResponse.user_code`
    * Changed the format of `AuthorizationCodeSessionAuthenticateRequest.code`
    * Changed the format of `AuthorizationCodeSessionAuthenticateRequest.code_verifier`
    * Changed the format of `MagicAuthCodeSessionAuthenticateRequest.code`
    * Changed the format of `EmailVerificationCodeSessionAuthenticateRequest.code`
    * Changed the format of `MfaTotpSessionAuthenticateRequest.code`
    * Changed the format of `RadarEmailChallengeCodeSessionAuthenticateRequest.code`
    * Changed the format of `RadarSmsChallengeCodeSessionAuthenticateRequest.code`
    * Changed the format of `DeviceCodeSessionAuthenticateRequest.device_code`
    * Changed the format of `Invitation.accept_invitation_url`
    * Changed the format of `MagicAuthSendMagicAuthCodeAndReturnResponse.code`
  * **[radar](https://workos.com/docs/reference/radar)**:
    * Changed the format of `RadarChallenge.code`
  * **[vault](https://workos.com/docs/reference/vault)**:
    * Changed the format of `CreateObjectRequest.value`
    * Changed the format of `VaultObject.value`
    * Changed the format of `UpdateObjectRequest.value`

  **Fixes**
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Removed `userland_user` from `CreateDataIntegrationOwnership`
    * Removed `userland_user` from `DataIntegrationOwnership`
    * Changed errors for endpoint `POST /user_management/users/{user_id}/connected_accounts/{slug}`
    * Changed errors for endpoint `PUT /data-integrations/{slug}/api-key`
    * Changed errors for endpoint `PUT /data-integrations/{slug}/client-credentials`
    * Changed errors for endpoint `POST /data-integrations/{slug}/credentials`
    * Changed errors for endpoint `POST /data-integrations/{provider}/token`
    * Changed errors for endpoint `GET /user_management/users/{user_id}/connected_accounts/{slug}`
    * Changed errors for endpoint `PUT /user_management/users/{user_id}/connected_accounts/{slug}`
    * Changed errors for endpoint `DELETE /user_management/users/{user_id}/connected_accounts/{slug}`
    * Changed the type of `DataIntegrationInstallation.user_id`

* [#444](https://github.com/workos/workos-kotlin/pull/444) fix(generated): regenerate from spec (1 change)

  **Features**
  * **[multi_factor_auth](https://workos.com/docs/reference/authkit/mfa)**:
    * Changed errors for endpoint `POST /auth/factors/{id}/challenge`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `connection_owner` to `DataIntegrationsListResponseData`
    * Added enum `DataIntegrationsListResponseDataConnectionOwner`
    * Added `connection_role` to `DataIntegrationsListResponseDataConnectedAccount`
    * Added `account_identifier` to `DataIntegrationsListResponseDataConnectedAccount`
    * Added `account_display_name` to `DataIntegrationsListResponseDataConnectedAccount`
    * Added enum `DataIntegrationsListResponseDataConnectedAccountConnectionRole`
    * Added `connection_role` to `DataIntegrationInstallation`
    * Added `account_identifier` to `DataIntegrationInstallation`
    * Added `account_display_name` to `DataIntegrationInstallation`
    * Added enum `DataIntegrationInstallationConnectionRole`
    * Added `connection_owner` to `DataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added enum `DataIntegrationsGetDataIntegrationAuthorizeUrlRequestConnectionOwner`
    * Added the organization connected-account operations on `Pipes`: `client.pipes.getOrganizationConnectedAccount`, `createOrganizationConnectedAccount`, `updateOrganizationConnectedAccount`, `deleteOrganizationConnectedAccount`, `listOrganizationDataProviders`
  * **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    * Added `connection_role` to `ConnectedAccount`
    * Added `account_identifier` to `ConnectedAccount`
    * Added `account_display_name` to `ConnectedAccount`
    * Added enum `ConnectedAccountConnectionRole`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `pipes.account_connection.add_failed` to `CreateWebhookEndpointEvents`
    * Added `pipes.account_connection.connected` to `CreateWebhookEndpointEvents`
    * Added `pipes.account_connection.connection_failed` to `CreateWebhookEndpointEvents`
    * Added `pipes.account_connection.disconnected` to `CreateWebhookEndpointEvents`
    * Added `pipes.account_connection.reauthorization_needed` to `CreateWebhookEndpointEvents`
    * Added `pipes.account_connection.add_failed` to `UpdateWebhookEndpointEvents`
    * Added `pipes.account_connection.connected` to `UpdateWebhookEndpointEvents`
    * Added `pipes.account_connection.connection_failed` to `UpdateWebhookEndpointEvents`
    * Added `pipes.account_connection.disconnected` to `UpdateWebhookEndpointEvents`
    * Added `pipes.account_connection.reauthorization_needed` to `UpdateWebhookEndpointEvents`

  **Fixes**
  * **[multi_factor_auth](https://workos.com/docs/reference/authkit/mfa)**:
    * Changed errors for endpoint `POST /auth/factors/{id}/challenge`

* [#445](https://github.com/workos/workos-kotlin/pull/445) fix(generated): regenerate from spec (1 change)

  **Fixes**
  * **[multi_factor_auth](https://workos.com/docs/reference/authkit/mfa)**:
    * Changed errors for endpoint `POST /auth/factors/{id}/challenge`

## [7.3.0](https://github.com/workos/workos-kotlin/compare/v7.2.0...v7.3.0) (2026-09-01)

### Bug Fixes

* **deps:** update minor and patch updates ([#424](https://github.com/workos/workos-kotlin/issues/424)) ([c40d8a6](https://github.com/workos/workos-kotlin/commit/c40d8a63b474f910dd269e9b958e17d7e6a71b2e))

* [#428](https://github.com/workos/workos-kotlin/pull/428) feat(generated)!: regenerate from spec (4 changes)

  **⚠️ Breaking**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Removed service `Agents`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Removed model `TokenBody`
    * Removed enum `TokenBodyGrantType`
    * Removed model `TokenQuery`
    * Changed parameter `SSO.token.grant_type`

  **Features**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Added model `AgentBlueprint`
    * Added model `AgentInstance`
    * Added model `AgentToken`
    * Added model `AgentInstanceSession`
    * Added model `AgentBlueprintInvocableBy`
    * Added model `AgentBlueprintSessionSetting`
    * Added model `AgentBlueprintsCreateRequest`
    * Added model `AgentBlueprintsCreateRequestInvocableBy`
    * Added model `AgentBlueprintsCreateRequestSessionSetting`
    * Added model `AgentBlueprintsUpdateRequest`
    * Added model `AgentBlueprintsUpdateRequestInvocableBy`
    * Added model `AgentBlueprintsUpdateRequestSessionSetting`
    * Added model `AgentBlueprintsTokenMintTokenRequest`
    * Added enum `AgentInstanceType`
    * Added enum `AgentInstanceSessionStatus`
    * Added enum `AgentBlueprintsTokenMintTokenRequestType`
  * **agents_blueprints**:
    * Added service `AgentsBlueprints`
  * **agents_blueprints_tokens**:
    * Added service `AgentsBlueprintsTokens`
  * **agents_instances**:
    * Added service `AgentsInstances`
  * **agents_registrations**:
    * Added service `AgentsRegistrations`
  * **agents_sessions**:
    * Added service `AgentsSessions`
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Added `retention_period` to `UpdateAuditLogsRetention`
    * Made `UpdateAuditLogsRetention.retention_period_in_days` optional
    * Added enum `UpdateAuditLogsRetentionRetentionPeriod`
    * Added model `CreateItContact`
    * Added model `InviteItContact`
    * Added model `ItContact`
    * Added model `ItContactList`
    * Added model `ItContactListListMetadata`
    * Added enum `InviteItContactIntents`
    * Added service `OrganizationsItContacts`
  * **platform_teams**:
    * Added model `CreateTeam`
    * Added model `Team`
    * Added enum `TeamProductionState`
    * Added service `PlatformTeams`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Added model `TokenQuery`
    * Added enum `TokenQueryGrantType`
    * Added model `CreateConnectionKeyPair`
    * Added model `CreateConnectionSAMLOptions`
    * Added model `CreateConnectionOidcOptions`
    * Added model `CreateConnectionStandardAttributes`
    * Added model `CreateConnectionAttributeMaps`
    * Added model `CreateConnection`
    * Added model `PatchConnectionSAMLOptions`
    * Added model `PatchConnectionOidcOptions`
    * Added model `PatchConnectionStandardAttributes`
    * Added model `PatchConnectionAttributeMaps`
    * Added model `PatchConnection`
    * Added model `CreateSAMLIdpSigningCertificate`
    * Added model `SAMLIdpSigningCertificate`
    * Added model `SAMLIdpSigningCertificateList`
    * Added model `SAMLSpEncryptionCertificate`
    * Added model `SAMLSpEncryptionCertificateList`
    * Added model `SAMLSpSigningCertificate`
    * Added enum `CreateConnectionOidcOptionsIdTokenSignatureAlgorithm`
    * Added enum `PatchConnectionOidcOptionsIdTokenSignatureAlgorithm`
    * Added endpoint `POST /connections`
    * Added endpoint `GET /connections/{connectionId}/saml_idp_signing_certs`
    * Added endpoint `POST /connections/{connectionId}/saml_idp_signing_certs`
    * Added endpoint `DELETE /connections/{connectionId}/saml_idp_signing_certs/{certificateId}`
    * Added endpoint `GET /connections/{connectionId}/saml_sp_encryption_certs`
    * Added endpoint `POST /connections/{connectionId}/saml_sp_encryption_certs`
    * Added endpoint `DELETE /connections/{connectionId}/saml_sp_encryption_certs/{certificateId}`
    * Added endpoint `GET /connections/{connectionId}/saml_sp_signing_cert`
    * Added endpoint `POST /connections/{connectionId}/saml_sp_signing_cert`
    * Added endpoint `DELETE /connections/{connectionId}/saml_sp_signing_cert/{certificateId}`
    * Added endpoint `PATCH /connections/{id}`
    * Added model `TokenBody`
    * Added enum `TokenBodyGrantType`
    * Added enum `SSOGrantType`
    * Changed required status for parameter `SSO.token.code`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added enum `CreateConnectionOidcOptionsTokenAuthenticationMethod`
    * Added enum `PatchConnectionOidcOptionsTokenAuthenticationMethod`
    * Added model `EmailCompletionSessionAuthenticateRequest`
    * Added model `CreateWaitlistEntry`
    * Added model `Waitlist`
    * Added model `WaitlistEntry`
    * Added enum `WaitlistEntryState`
    * Added enum `UserManagementWaitlistsState`
    * Added service `UserManagementWaitlists`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `agent.instance.created` to `CreateWebhookEndpointEvents`
    * Added `agent.instance.deleted` to `CreateWebhookEndpointEvents`
    * Added `agent.instance.session.created` to `CreateWebhookEndpointEvents`
    * Added `agent.instance.session.revoked` to `CreateWebhookEndpointEvents`
    * Added `agent.instance.created` to `UpdateWebhookEndpointEvents`
    * Added `agent.instance.deleted` to `UpdateWebhookEndpointEvents`
    * Added `agent.instance.session.created` to `UpdateWebhookEndpointEvents`
    * Added `agent.instance.session.revoked` to `UpdateWebhookEndpointEvents`
    * Added `agent.blueprint.created` to `CreateWebhookEndpointEvents`
    * Added `agent.blueprint.deleted` to `CreateWebhookEndpointEvents`
    * Added `agent.blueprint.updated` to `CreateWebhookEndpointEvents`
    * Added `agent.blueprint.created` to `UpdateWebhookEndpointEvents`
    * Added `agent.blueprint.deleted` to `UpdateWebhookEndpointEvents`
    * Added `agent.blueprint.updated` to `UpdateWebhookEndpointEvents`

  **Fixes**
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Changed request body of `SSO.token` from `TokenBody` to `TokenQuery`
    * Removed `DiscordOAuth` from `ConnectionType`
    * Removed `GrokOAuth` from `ConnectionType`
    * Removed `XOAuth` from `ConnectionType`
    * Removed `DiscordOAuth` from `ProfileConnectionType`
    * Removed `GrokOAuth` from `ProfileConnectionType`
    * Removed `XOAuth` from `ProfileConnectionType`
    * Removed `DiscordOAuth` from `ConnectionsConnectionType`
    * Removed `GrokOAuth` from `ConnectionsConnectionType`
    * Removed `XOAuth` from `ConnectionsConnectionType`
    * Changed request body of `SSO.token` from `TokenQuery` to `TokenBody`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed request body for `UserManagementAuthentication.authenticate`
    * Changed errors for endpoint `POST /user_management/authenticate`
    * Removed `DiscordOAuth` from `AuthenticateResponseAuthenticationMethod`
    * Removed `GrokOAuth` from `AuthenticateResponseAuthenticationMethod`
    * Removed `XOAuth` from `AuthenticateResponseAuthenticationMethod`
    * Removed `DiscordOAuth` from `UserIdentitiesGetItemProvider`
    * Removed `GrokOAuth` from `UserIdentitiesGetItemProvider`
    * Removed `XOAuth` from `UserIdentitiesGetItemProvider`
    * Changed errors for endpoint `DELETE /user_management/users/{id}`

* [#430](https://github.com/workos/workos-kotlin/pull/430) fix(generated): regenerate from spec

  **Features**
  * **[agents](https://workos.com/docs/reference/agents)**:
    * Made `AgentBlueprintsCreateRequest.session_settings` optional
    * Added model `AgentTokenValidation`
    * Added model `AgentBlueprintsTokenValidateTokenRequest`
  * **agents_blueprints_tokens**:
    * Added endpoint `POST /agents/blueprints/{agent_blueprint_id}/tokens/validate`

## [7.2.0](https://github.com/workos/workos-kotlin/compare/v7.1.0...v7.2.0) (2026-08-11)

* [#420](https://github.com/workos/workos-kotlin/pull/420) feat(generated)!: regenerate from spec (3 changes)

  **⚠️ Breaking**
  * **[events](https://workos.com/docs/reference/events)**:
    * Changed required status for parameter `Events.list.events`

  **Features**
  * **[groups](https://workos.com/docs/reference/groups)**:
    * Added parameter `Groups.list.search`
  * **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    * Added `client_id` to `ConnectedAccount`
    * Added `client_secret_last_4` to `ConnectedAccount`
    * Added `config` to `ConnectedAccount`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `client_id` to `DataIntegrationsListResponseDataConnectedAccount`
    * Added `client_secret_last_4` to `DataIntegrationsListResponseDataConnectedAccount`
    * Added `config` to `DataIntegrationsListResponseDataConnectedAccount`
    * Changed errors for endpoint `POST /data-integrations/{slug}/credentials`
    * Made `CustomProviderDefinition.authorization_url` optional
    * Made `CustomProviderDefinition.token_url` optional
    * Added model `DataIntegrationsUpsertClientCredentialsRequest`
    * Added `client_credentials` to `CreateDataIntegrationAuthMethods`
    * Added endpoint `PUT /data-integrations/{slug}/client-credentials`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Added `XOAuth` to `ConnectionType`
    * Added `XOAuth` to `ProfileConnectionType`
    * Added `XOAuth` to `ConnectionsConnectionType`
    * Added `GrokOAuth` to `ConnectionType`
    * Added `GrokOAuth` to `ProfileConnectionType`
    * Added `GrokOAuth` to `ConnectionsConnectionType`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `DELETE /user_management/users/{id}`
    * Added `password_salt_position` to `CreateUser`
    * Added `password_salt_position` to `UpdateUser`
    * Made `RadarSmsChallengeCodeSessionAuthenticateRequest.verification_id` optional
    * Made `RadarSmsChallengeCodeSessionAuthenticateRequest.phone_number` optional
    * Added enum `CreateUserPasswordSaltPosition`
    * Added enum `UpdateUserPasswordSaltPosition`
    * Added `XOAuth` to `AuthenticateResponseAuthenticationMethod`
    * Added `XOAuth` to `UserIdentitiesGetItemProvider`
    * Added `GrokOAuth` to `AuthenticateResponseAuthenticationMethod`
    * Added `GrokOAuth` to `UserIdentitiesGetItemProvider`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `agent.registration.refreshed` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.refreshed` to `UpdateWebhookEndpointEvents`

  **Fixes**
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Changed the type of `DataIntegration.credentials`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/authenticate`
    * Changed errors for endpoint `POST /user_management/users`
    * Changed errors for endpoint `PUT /user_management/users/{id}`

## [7.1.0](https://github.com/workos/workos-kotlin/compare/v7.0.0...v7.1.0) (2026-07-28)

* [#417](https://github.com/workos/workos-kotlin/pull/417) feat(generated)!: regenerate from spec (1 change)

  **Features**
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added `config` to `DataIntegrationsGetDataIntegrationAuthorizeUrlRequest`
    * Added `client_credentials` to `DataIntegrationAuthMethods`
    * Added `client_credentials` to `DataIntegrationsListResponseDataAuthMethods`
    * Added `client_credentials` to `DataIntegrationsListResponseDataConnectedAccountAuthMethod`
    * Added `config` to Pipes models
  * **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    * Added `client_credentials` to `ConnectedAccountAuthMethod`

  **Fixes**
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed errors for endpoint `POST /user_management/invitations`
    * Changed errors for endpoint `POST /user_management/invitations/{id}/resend`
    * Changed errors for endpoint `POST /user_management/magic_auth`
    * Changed errors for endpoint `POST /user_management/authenticate`

* [#419](https://github.com/workos/workos-kotlin/pull/419) fix(generated): regenerate from spec

  **Fixes**
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Removed `callback_endpoint` from `Connection`

## [7.0.0](https://github.com/workos/workos-kotlin/compare/v6.5.0...v7.0.0) (2026-07-22)

### Bug Fixes

* **deps:** update minor and patch updates ([#411](https://github.com/workos/workos-kotlin/issues/411)) ([3508079](https://github.com/workos/workos-kotlin/commit/3508079a769c42726cdb96b6a8ca99d17b47cc2a))
* Encode sessionId path segment in Passwordless.sendSession ([#416](https://github.com/workos/workos-kotlin/issues/416)) ([84bd99e](https://github.com/workos/workos-kotlin/commit/84bd99e0851f1f3d7af641ff0c48df81a1a37c44))

* [#414](https://github.com/workos/workos-kotlin/pull/414) feat(generated)!: regenerate from spec (4 changes)

  **Features**
  * **agents**:
    * Added model `ClaimViewResponse`
    * Added model `ClaimViewResponseOrganization`
    * Added model `AgentAdminLinkClaimAttemptToExternalUserRequest`
    * Added model `AgentAdminLinkClaimAttemptToExternalUserRequestUser`
    * Added enum `ClaimViewResponseStatus`
    * Added endpoint `PATCH /agents/claims/attempts`
    * Added model `AgentRegistration`
    * Added model `AgentCredentialValidation`
    * Added model `AgentRegistrationAgentIdentity`
    * Added model `AgentRegistrationClaim`
    * Added model `AgentAdminValidateCredentialRequest`
    * Added model `AgentRegistrationClaimClaimCompletion`
    * Added enum `AgentRegistrationStatus`
    * Added enum `AgentRegistrationKind`
    * Added enum `AgentAdminValidateCredentialRequestType`
    * Added service `Agents`
  * **[api_keys](https://workos.com/docs/reference/authkit/api-keys)**:
    * Added `agent_registration_id` to `ApiKeyValidationResponse`
  * **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    * Added enum `ApplicationsRegistrationTypes`
    * Added parameter `Applications.list.registration_types`
  * **[directory_sync](https://workos.com/docs/reference/directory-sync)**:
    * Added parameter `DirectoryUsers.list.idp_id`
    * Added parameter `DirectoryUsers.list.email`
  * **[organizations](https://workos.com/docs/reference/organization)**:
    * Added model `OrganizationAuthorizedConnectApplicationList`
    * Added model `OrganizationAuthorizedConnectApplicationListData`
    * Added model `OrganizationAuthorizedConnectApplicationListListMetadata`
    * Added service `OrganizationsAuthorizedApplications`
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added model `DataIntegrationInstallation`
    * Added `auth_methods` to `CreateDataIntegration`
    * Added `api_key` to `CreateDataIntegration`
    * Added `api_key` to `UpdateDataIntegration`
    * Added `auth_methods` to `DataIntegration`
    * Added `installation` to `DataIntegration`
    * Added enum `CreateDataIntegrationAuthMethods`
    * Added enum `DataIntegrationAuthMethods`
    * Added model `DataIntegrationCredentialsResponse`
    * Added model `DataIntegrationCredentialsResponseCredential`
    * Added model `DataIntegrationsUpsertApiKeyRequest`
    * Added model `DataIntegrationsVendCredentialsRequest`
    * Added enum `DataIntegrationCredentialsResponseError`
    * Added endpoint `PUT /data-integrations/{slug}/api-key`
    * Added endpoint `POST /data-integrations/{slug}/credentials`
  * **[sso](https://workos.com/docs/reference/sso)**:
    * Added parameter `SSO.authorize.prompt`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added `ssha256` to `CreateUserPasswordHashType`
    * Added `ssha256` to `UpdateUserPasswordHashType`
    * Added endpoint `GET /user_management/radar_challenges/{id}`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `agent.registration.revoked` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.revoked` to `UpdateWebhookEndpointEvents`
    * Added `agent.registration.deleted` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.deleted` to `UpdateWebhookEndpointEvents`
    * Added `radar.challenge_created` to `CreateWebhookEndpointEvents`
    * Added `radar.challenge_created` to `UpdateWebhookEndpointEvents`
    * Added `agent.registration.expired` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.expired` to `UpdateWebhookEndpointEvents`
  * **[widgets](https://workos.com/docs/reference/widgets)**:
    * Made `WidgetSessionToken.organization_id` optional

* [#415](https://github.com/workos/workos-kotlin/pull/415) feat(generated)!: regenerate from spec (5 changes)

  **⚠️ Breaking**
  * **[admin_portal](https://workos.com/docs/reference/admin-portal)**:
    * SDK surface change: Symbol "IntentOptions" was removed
  * **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    * SDK surface change: Symbol "ConnectedAccountDto" was removed
  * **[organization_domains](https://workos.com/docs/reference/domain-verification)**:
    * SDK surface change: Symbol "DomainVerificationIntentOptions" was removed
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * SDK surface change: Symbol "DataIntegrationCredentialsDto" was removed
  * **[sso](https://workos.com/docs/reference/sso)**:
    * SDK surface change: Symbol "SSOIntentOptions" was removed

## [6.5.0](https://github.com/workos/workos-kotlin/compare/v6.4.0...v6.5.0) (2026-07-06)

* [#408](https://github.com/workos/workos-kotlin/pull/408) fix(generated): regenerate from spec

  **Features**
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added model `UserRoleAssignmentSource`
    * Added `source` to `UserRoleAssignment`
    * Added enum `UserRoleAssignmentSourceType`
    * Added parameter `UserManagementAuthentication.authorize.max_age`
    * Added endpoint `GET /user_management/cors_origins`
    * Added endpoint `GET /user_management/redirect_uris`

  **Fixes**
  * Restore mistakenly removed CreateMagicAuth logic from previous release

## [6.4.0](https://github.com/workos/workos-kotlin/compare/v6.3.0...v6.4.0) (2026-07-02)

* [#402](https://github.com/workos/workos-kotlin/pull/402) fix(generated): regenerate from spec

  **Features**
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added model `DataIntegrationCredentialsResponse`
    * Added model `DataIntegrationCredentialsResponseCredential`
    * Added model `DataIntegrationsUpsertApiKeyRequest`
    * Added model `DataIntegrationsVendCredentialsRequest`
    * Added enum `DataIntegrationCredentialsResponseError`
    * Added endpoint `PUT /data-integrations/{slug}/api-key`
    * Added endpoint `POST /data-integrations/{slug}/credentials`

* [#404](https://github.com/workos/workos-kotlin/pull/404) fix(generated): regenerate from spec

  **⚠️ Breaking**
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Removed model `SessionReauthenticated`
    * Removed model `SessionReauthenticatedData`
    * Removed model `SessionReauthenticatedDataImpersonator`
    * Removed enum `SessionReauthenticatedDataAuthMethod`
    * Removed enum `SessionReauthenticatedDataStatus`

  **Features**
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `agent.registration.created` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.claim.attempt.created` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.claim.completed` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.credential.issued` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.organization.switched` to `CreateWebhookEndpointEvents`
    * Added `authentication.reauthentication_succeeded` to `CreateWebhookEndpointEvents`
    * Added `agent.registration.created` to `UpdateWebhookEndpointEvents`
    * Added `agent.registration.claim.attempt.created` to `UpdateWebhookEndpointEvents`
    * Added `agent.registration.claim.completed` to `UpdateWebhookEndpointEvents`
    * Added `agent.registration.credential.issued` to `UpdateWebhookEndpointEvents`
    * Added `agent.registration.organization.switched` to `UpdateWebhookEndpointEvents`
    * Added `authentication.reauthentication_succeeded` to `UpdateWebhookEndpointEvents`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `session.reauthenticated` to `CreateWebhookEndpointEvents`
    * Added `session.reauthenticated` to `UpdateWebhookEndpointEvents`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Added `pipes.connected_account.connection_failed` to `CreateWebhookEndpointEvents`
    * Added `pipes.connected_account.connection_failed` to `UpdateWebhookEndpointEvents`
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added model `UserRoleAssignmentSource`
    * Added `source` to `UserRoleAssignment`
    * Added enum `UserRoleAssignmentSourceType`
    * Added parameter `UserManagementAuthentication.authorize.max_age`
    * Added endpoint `GET /user_management/cors_origins`
    * Added endpoint `GET /user_management/redirect_uris`
  * **[audit_logs](https://workos.com/docs/reference/audit-logs)**:
    * Changed the format of `AuditLogExportCreation.range_start`
    * Changed the format of `AuditLogExportCreation.range_end`
  * **[audit_logs](https://workos.com/docs/reference/audit-logs)**:
    * Added `expired` to `AuditLogExportState`

  **Fixes**
  * **[admin_portal](https://workos.com/docs/reference/admin-portal)**:
    * Removed `intent_options` from `GenerateLink`
  * **[webhooks](https://workos.com/docs/reference/webhooks)**:
    * Removed `session.reauthenticated` from `CreateWebhookEndpointEvents`
    * Removed `session.reauthenticated` from `UpdateWebhookEndpointEvents`

* [#406](https://github.com/workos/workos-kotlin/pull/406) feat(generated): regenerate from spec (1 change)

  **Features**
  * **[pipes](https://workos.com/docs/reference/pipes)**:
    * Added model `DataIntegrationCredentialsDto`
    * Added model `CustomProviderDefinition`
    * Added model `CreateDataIntegration`
    * Added model `UpdateCustomProviderDefinition`
    * Added model `UpdateDataIntegration`
    * Added model `DataIntegration`
    * Added model `DataIntegrationList`
    * Added model `DataIntegrationListListMetadata`
    * Added model `DataIntegrationCredential`
    * Added model `DataIntegrationCustomProvider`
    * Added enum `DataIntegrationCredentialsType`
    * Added enum `CustomProviderDefinitionAuthenticateVia`
    * Added enum `UpdateCustomProviderDefinitionAuthenticateVia`
    * Added enum `DataIntegrationState`
    * Added enum `DataIntegrationCredentialType`
    * Added enum `DataIntegrationCustomProviderAuthenticateVia`
    * Added endpoint `GET /data-integrations`
    * Added endpoint `POST /data-integrations`
    * Added endpoint `GET /data-integrations/{slug}`
    * Added endpoint `PUT /data-integrations/{slug}`
    * Added endpoint `DELETE /data-integrations/{slug}`
    * Added endpoint `POST /user_management/users/{user_id}/connected_accounts/{slug}`
    * Added endpoint `PUT /user_management/users/{user_id}/connected_accounts/{slug}`

* [#407](https://github.com/workos/workos-kotlin/pull/407) feat(generated): regenerate from spec (2 changes)

  **Features**
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Added model `SendRadarSmsChallenge`
    * Added model `SendRadarSmsChallengeResponse`
    * Added model `UrnWorkosOAuthGrantTypeRadarEmailChallengeCodeSessionAuthenticateRequest`
    * Added model `UrnWorkosOAuthGrantTypeRadarSmsChallengeCodeSessionAuthenticateRequest`
    * Added model `MagicAuthSendMagicAuthCodeAndReturnResponse`
    * Added model `UserCreateResponse`
    * Added `ip_address` to `CreateMagicCodeAndReturn`
    * Added `user_agent` to `CreateMagicCodeAndReturn`
    * Added `radar_auth_attempt_id` to `CreateMagicCodeAndReturn`
    * Added `signals_id` to `CreateMagicCodeAndReturn`
    * Added `ip_address` to `CreateUser`
    * Added `user_agent` to `CreateUser`
    * Added `signals_id` to `CreateUser`
    * Added `signals_id` to `AuthorizationCodeSessionAuthenticateRequest`
    * Added `signals_id` to `PasswordSessionAuthenticateRequest`
    * Added `radar_auth_attempt_id` to `PasswordSessionAuthenticateRequest`
    * Added `radar_auth_attempt_id` to `UrnWorkosOAuthGrantTypeMagicAuthCodeSessionAuthenticateRequest`
    * Added endpoint `POST /user_management/radar_challenges`
  * **[radar](https://workos.com/docs/reference/radar)**:
    * Added `signals_id` to `RadarStandaloneAssessRequest`

  **Fixes**
  * **[user_management](https://workos.com/docs/reference/authkit/user)**:
    * Changed request body for `UserManagementAuthentication.authenticate`
    * Changed response of `UserManagementUsers.create` from `User` to `UserCreateResponse`
    * Changed response of `UserManagementMagicAuth.sendMagicAuthCodeAndReturn` from `MagicAuth` to `MagicAuthSendMagicAuthCodeAndReturnResponse`

## [6.3.0](https://github.com/workos/workos-kotlin/compare/v6.2.0...v6.3.0) (2026-06-30)

* [#398](https://github.com/workos/workos-kotlin/pull/398) fix(generated): regenerate from spec

  **Fixes**
  * **[organization_membership](https://workos.com/docs/reference/authkit/organization-membership)**:
    * Added `roles` to organization membership models

## [6.2.0](https://github.com/workos/workos-kotlin/compare/v6.1.0...v6.2.0) (2026-06-18)

- [#395](https://github.com/workos/workos-kotlin/pull/395) feat(generated)!: regenerate from spec (11 changes)

  **⚠️ Breaking**
  - **[organization_membership](https://workos.com/docs/reference/authkit/organization-membership)**:
    - Changed response of `UserManagementOrganizationMembership.list` from `UserOrganizationMembership` to `UserOrganizationMembershipList`
  - **[pipes](https://workos.com/docs/reference/pipes)**:
    - SDK surface change: `Pipes.createDataIntegrationToken` was renamed to `Pipes.getAccessToken`
  - **[user_management](https://workos.com/docs/reference/authkit/user)**:
    - Changed response of `UserManagementInvitations.list` from `UserInvite` to `UserInviteList`

  **Features**
  - **[authorization](https://workos.com/docs/reference/fga)**:
    - Added model `ReplaceGroupRoleAssignmentEntry`
    - Added model `ReplaceGroupRoleAssignments`
    - Added model `DeleteGroupRoleAssignmentsByCriteria`
    - Added endpoint `POST /authorization/groups/{group_id}/role_assignments`
    - Added endpoint `PUT /authorization/groups/{group_id}/role_assignments`
    - Added endpoint `DELETE /authorization/groups/{group_id}/role_assignments`
    - Added endpoint `GET /authorization/groups/{group_id}/role_assignments/{role_assignment_id}`
    - Added endpoint `DELETE /authorization/groups/{group_id}/role_assignments/{role_assignment_id}`
  - **[client](https://workos.com/docs/reference)**:
    - Added model `ClientApiToken`
    - Added model `ClientApiTokenResponse`
    - Added service `Client`
  - **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    - Added `auth_method` to `ConnectedAccount`
    - Added `api_key_last_4` to `ConnectedAccount`
    - Added enum `ConnectedAccountAuthMethod`
  - **[groups](https://workos.com/docs/reference/groups)**:
    - Added model `CreateGroupRoleAssignment`
    - Added model `GroupRoleAssignment`
    - Added model `GroupRoleAssignmentList`
    - Added model `GroupRoleAssignmentResource`
  - **[organization_membership](https://workos.com/docs/reference/authkit/organization-membership)**:
    - Added model `UserOrganizationMembershipList`
    - Added model `UserOrganizationMembershipListListMetadata`
  - **[pipes](https://workos.com/docs/reference/pipes)**:
    - Added model `DataIntegrationCredentials`
    - Added model `DataIntegrationConfigurationResponse`
    - Added model `DataIntegrationConfigurationListResponse`
    - Added model `ConfigureDataIntegrationBody`
    - Added `auth_methods` to `DataIntegrationsListResponseData`
    - Added `auth_method` to `DataIntegrationsListResponseDataConnectedAccount`
    - Added `api_key_last_4` to `DataIntegrationsListResponseDataConnectedAccount`
    - Added enum `DataIntegrationCredentialsCredentialsType`
    - Added enum `DataIntegrationsListResponseDataAuthMethods`
    - Added enum `DataIntegrationsListResponseDataConnectedAccountAuthMethod`
    - Added service `PipesProvider`
  - **[user_management](https://workos.com/docs/reference/authkit/user)**:
    - Added model `UserInviteList`
    - Added model `UserInviteListListMetadata`
    - Made `AuthorizationCodeSessionAuthenticateRequest.client_secret` optional
    - Made `RefreshTokenSessionAuthenticateRequest.client_secret` optional
  - **[widgets](https://workos.com/docs/reference/widgets)**:
    - Added `widgets:pipes:manage` to `WidgetSessionTokenScopes`

## [6.1.0](https://github.com/workos/workos-kotlin/compare/v6.0.0...v6.1.0) (2026-06-17)

### Bug Fixes

* **deps:** update minor and patch updates ([#393](https://github.com/workos/workos-kotlin/issues/393)) ([9c224b9](https://github.com/workos/workos-kotlin/commit/9c224b932547d3aeb080294982ab0bbb98abab54))
* **renovate:** explicitly enable minor and patch updates ([#389](https://github.com/workos/workos-kotlin/issues/389)) ([bce61a6](https://github.com/workos/workos-kotlin/commit/bce61a67f13472a40c2a657614d92342d95dc130))

- [#391](https://github.com/workos/workos-kotlin/pull/391) feat(generated): regenerate from spec (9 changes)

  **Features**
  - **[api_keys](https://workos.com/docs/reference/authkit/api-keys)**:
    - Added model `ExpireApiKey`
    - Added model `ApiKeyUpdated`
    - Added model `ApiKeyUpdatedData`
    - Added model `ApiKeyUpdatedDataOwner`
    - Added model `UserApiKeyUpdatedDataOwner`
    - Added model `ApiKeyUpdatedDataPreviousAttribute`
    - Added endpoint `POST /api_keys/{id}/expire`
  - **[audit_logs](https://workos.com/docs/reference/audit-logs)**:
    - Added `Snowflake` to `AuditLogConfigurationLogStreamType`
  - **[connect](https://workos.com/docs/reference/workos-connect/standalone)**:
    - Added `name` to `UserObject`
  - **[directory_sync](https://workos.com/docs/reference/directory-sync)**:
    - Added model `DsyncTokenCreated`
    - Added model `DsyncTokenCreatedData`
    - Added model `DsyncTokenRevoked`
    - Added model `DsyncTokenRevokedData`
  - **[user_management](https://workos.com/docs/reference/authkit/user)**:
    - Added `name` to user management models
  - **[webhooks](https://workos.com/docs/reference/webhooks)**:
    - Added `api_key.updated` to `CreateWebhookEndpointEvents`
    - Added `api_key.updated` to `UpdateWebhookEndpointEvents`

## [6.0.0](https://github.com/workos/workos-kotlin/compare/v5.1.0...v6.0.0) (2026-05-26)

### Bug Fixes

* **deps:** update dependency com.nimbusds:nimbus-jose-jwt to v10 ([#384](https://github.com/workos/workos-kotlin/issues/384)) ([b866a33](https://github.com/workos/workos-kotlin/commit/b866a33c790fdaf91610435dbcd2db588ba07463))
* **deps:** update dependency com.squareup.okhttp3:okhttp to v5 ([#385](https://github.com/workos/workos-kotlin/issues/385)) ([8d20796](https://github.com/workos/workos-kotlin/commit/8d20796f671c33862fc1987eb9ee7f2af490b34a))
* **deps:** update dependency org.jetbrains.kotlinx:kotlinx-coroutines-core to v1.11.0 ([#381](https://github.com/workos/workos-kotlin/issues/381)) ([09130f0](https://github.com/workos/workos-kotlin/commit/09130f004d01b26eb0ef78cc33ac13c4c89439ae))

* [#388](https://github.com/workos/workos-kotlin/pull/388) feat(generated)!: regenerate from spec (13 changes)

  **⚠️ Breaking**
  * **vault:** Rewrite Vault service from auto-generated spec
    * Vault was previously a hand-maintained class; it is now auto-generated and accessible via `WorkOS.vault`
    * Renamed methods: `listObjects` → `listKv`, `createObject` → `createKv`, `readObject`/`readObjectByName` → `getKv`/`getName`, `getObjectMetadata` → `listKvMetadata`, `updateObject` → `updateKv`, `deleteObject` → `deleteKv`, `listObjectVersions` → `listKvVersions`, `decryptDataKey` → `createDecrypt`
    * Added new method: `createRekey`
    * Removed types previously defined in `Vault.kt`: `DataKey`, `DataKeyPair`, `VaultObject`, `ObjectDigest`, `ObjectUpdateBy`, `ObjectMetadata`, `ObjectVersion`, and `KeyContext` type alias — replaced by generated models in `com.workos.models.*`
    * Client-side `encrypt` and `decrypt` helper methods are preserved
  * **user_management:** Move organization membership methods to separate service
    * Removed organization membership methods from `UserManagement`: `listOrganizationMemberships`, `createOrganizationMembership`, `getOrganizationMembership`, `updateOrganizationMembership`, `deleteOrganizationMembership`, `deactivateOrganizationMembership`, `reactivateOrganizationMembership`
    * These methods are now available on the new `OrganizationMembershipService` as `list`, `create`, `get`, `update`, `delete`, `deactivate`, `reactivate`
    * Removed `CreateUserRole` class from `UserManagement` (now in `OrganizationMembershipService`)
    * Deleted `UserManagementOrganizationMembershipGroups` class and its package
    * Updated `WorkOS.userManagementOrganizationMembershipGroups` to `WorkOS.organizationMembership`
  * **authorization:** Remove search parameter from listResources operations
    * Removed `search` parameter from `listResources` method and related variants
    * Removed `search` parameter from `listResourcesById`, `listResourcesByExternalId`, and their suspend variants
    * Added new filter parameters to `listRoleAssignments`: `resourceId`, `resourceExternalId`, `resourceTypeSlug`
    * Added new filter parameter to `listRoleAssignmentsForResourceByExternalId`: `roleSlug`
    * Added new filter parameter to `listRoleAssignmentsForResource`: `roleSlug`
  * **radar:** Remove device fingerprint and bot score parameters from createAttempt
    * Removed `deviceFingerprint` parameter from `Radar.createAttempt` and `createAttemptSuspend`
    * Removed `botScore` parameter from `Radar.createAttempt` and `createAttemptSuspend`
    * Updated `RadarStandaloneAssessRequest` model to remove `device_fingerprint` and `bot_score` fields
  * **radar:** Update RadarStandaloneAssessRequestAction enum values
    * Removed enum values: `Login`, `Signup`, `SignUp2`, `SignIn2`, `SignIn3`, `SignUp3`
    * Changed `SignUp` value from 'sign up' to 'sign-up'
    * Changed `SignIn` value from 'sign in' to 'sign-in'
  * **radar:** Remove enum values from RadarStandaloneResponseControl
    * Removed `CredentialStuffing` enum value
    * Removed `IpSignUpRateLimit` enum value
  * **audit_logs:** Rename AuditLog model classes and update references
    * Renamed `AuditLogActionJson` to `AuditLogAction`
    * Renamed `AuditLogExportJson` to `AuditLogExport`
    * Renamed `AuditLogsRetentionJson` to `AuditLogsRetention`
    * Deleted `AuditLogSchemaJson`; its fields (`version`, `createdAt`, `objectType`) were absorbed into `AuditLogSchema`
    * Renamed `AuditLogSchemaJsonActor` to `AuditLogSchemaActorInput`
    * Renamed `AuditLogSchemaJsonTarget` to `AuditLogSchemaTargetInput`
    * Added new `AuditLogSchemaInput` model for create/update operations
    * Changed `AuditLogs.createSchema` parameter types from `AuditLogSchemaTarget`/`AuditLogSchemaActor` to `AuditLogSchemaTargetInput`/`AuditLogSchemaActorInput`
    * Updated all method return types and parameter types in `AuditLogs` service
  * **webhooks:** Rename WebhookEndpoint model and status enum
    * Renamed `WebhookEndpointJson` to `WebhookEndpoint`
    * Renamed `WebhookEndpointJsonStatus` to `WebhookEndpointStatus`
    * Updated `UpdateWebhookEndpointStatus` to alias the renamed status enum
    * Updated all Webhooks service method signatures and return types
    * Updated parameter type for `status` in `updateEndpoint` method
  * **generated:** Rename model classes and type aliases for consistency
    * Changed `ApplicationCredentialsListItem.last_used_at` field type from `String?` to `OffsetDateTime?`
    * Changed `NewConnectApplicationSecret.last_used_at` field type from `String?` to `OffsetDateTime?`
    * Updated `FlagRuleUpdatedContextConfiguredTargetOrganization` to be an alias for `Actor`
    * Updated `FlagRuleUpdatedContextPreviousAttributeContextConfiguredTargetOrganization` to be an alias for `Actor`
    * Changed `UserManagementAuthenticationScreenHint` to be an alias for `RadarStandaloneAssessRequestAction`

  **Features**
  * **organization_membership:** Add new OrganizationMembershipService with membership and group operations
    * New service `OrganizationMembershipService` providing organization membership management
    * Includes `list`, `create`, `get`, `update`, `delete`, `deactivate`, `reactivate` operations for memberships
    * Includes `listGroups` operation to list groups for a membership
    * All operations available in blocking and suspend variants
  * **vault:** Add `WorkOS.vault` accessor and new operations
    * Vault is now accessible via `WorkOS.vault` (previously not exposed on the `WorkOS` class)
    * Key operations: `createDataKey`, `createDecrypt`, `createRekey`
    * Object operations: `listKv`, `createKv`, `getName`, `getKv`, `updateKv`, `deleteKv`, `listKvMetadata`, `listKvVersions`
    * All operations available in blocking and suspend variants
  * **api_keys:** Add expires_at field to API key models and creation methods
    * Added `expires_at` field to `ApiKey`, `OrganizationApiKey`, `OrganizationApiKeyWithValue`, `UserApiKey`, `UserApiKeyWithValue` models
    * Added `expires_at` optional parameter to `createOrganizationApiKey` method in `ApiKeys` service
    * Added `expires_at` optional parameter to `createApiKey` method in `UserManagement` service
    * Added `expires_at` field to request models: `CreateOrganizationApiKey`, `CreateUserApiKey`
    * Added `expires_at` field to event data models: `ApiKeyCreatedData`, `ApiKeyRevokedData`
  * **webhooks:** Add pipe connected account webhook event types
    * Added three new webhook event types: `PIPES_CONNECTED_ACCOUNT_CONNECTED`, `PIPES_CONNECTED_ACCOUNT_DISCONNECTED`, `PIPES_CONNECTED_ACCOUNT_REAUTHORIZATION_NEEDED`
    * Added to both `CreateWebhookEndpointEvents` and `UpdateWebhookEndpointEvents` enums
    * Added corresponding event models: `PipesConnectedAccountConnected`, `PipesConnectedAccountDisconnected`, `PipesConnectedAccountReauthorizationNeeded`
  * **generated:** Add new models and enums
    * New Vault-related models: `CreateDataKeyRequest`, `CreateDataKeyResponse`, `CreateObjectRequest`, `DecryptRequest`, `DecryptResponse`, `DeleteObjectResponse`, `RekeyRequest`, `UpdateObjectRequest`
    * New Vault-related models: `Object`, `ObjectMetadata`, `ObjectSummary`, `ObjectVersion`, `ObjectWithoutValue`, `VersionListResponse`, `ListMetadata`
    * New general models: `Actor`, `ErrorResponse`
    * New Connect models: `ConnectApplicationM2M`, `ConnectApplicationOAuth`, `ConnectApplicationOAuthRedirectUris`
    * New enum: `PipeConnectedAccountState`
    * New enum: `SortOrder`
    * New event models: `PipeConnectedAccount`, `PipesConnectedAccountConnected`, `PipesConnectedAccountDisconnected`, `PipesConnectedAccountReauthorizationNeeded`
    * Updated `WorkOSEvent` to include new Pipes webhook event types

## [5.1.0](https://github.com/workos/workos-kotlin/compare/v5.0.0...v5.1.0) (2026-05-11)


### Features

* publish Dokka API docs to GitHub Pages ([#379](https://github.com/workos/workos-kotlin/issues/379)) ([8dbce54](https://github.com/workos/workos-kotlin/commit/8dbce542d61fbaa7332d6ce7f0cc806ca987be4f))


### Bug Fixes

* **deps:** update minor and patch updates ([#358](https://github.com/workos/workos-kotlin/issues/358)) ([74a45ff](https://github.com/workos/workos-kotlin/commit/74a45fff86e1b69fa562d8bea493a8ed6b6d048e))
* harden URL/token handling and webhook timestamp validation ([#380](https://github.com/workos/workos-kotlin/issues/380)) ([e10f2a3](https://github.com/workos/workos-kotlin/commit/e10f2a3d2a0f20378fb91b1fd2d30a75203317e5))
* mask each line of decoded signing key in release workflow ([0aa1609](https://github.com/workos/workos-kotlin/commit/0aa1609c868455af6ca9f561064f7b69bed5c546))

## [5.0.0](https://github.com/workos/workos-kotlin/compare/v4.25.0...v5.0.0) (2026-05-06)


### ⚠ BREAKING CHANGES

* Release the next major SDK version ([#357](https://github.com/workos/workos-kotlin/issues/357))
* Upgrade to Java 17 and migrate any Fuel-based HTTP customization to `OkHttpClient`
* Recreate `WorkOS` clients with constructor-based configuration instead of mutating `apiHostname`, `https`, or `port`
* Update service accessors and method names across the SDK, including renamed services such as `PortalApi` -> `AdminPortal`, `MfaApi` -> `MultiFactorAuth`, and `FgaApi` -> `Authorization`
* Replace per-service model, type, and builder imports with the consolidated shared packages and newer flat method arguments or option classes
* Adopt the new pagination, webhook verification, and request handling patterns used across v5
* Review any existing FGA integrations closely, since the v5 Authorization API is a redesign rather than a direct rename

### Features

* Release the next major SDK version ([#357](https://github.com/workos/workos-kotlin/issues/357)) ([0b2b9e8](https://github.com/workos/workos-kotlin/commit/0b2b9e86d63ed011ea7a4888fc14e39bc9326fcb))
* Regenerate service clients from the OpenAPI spec and standardize retries, pagination, request overrides, and error handling across the SDK
* Consolidate generated models and enums into shared packages to reduce service-specific surface area
* Move webhook signature verification to the standalone `Webhook` helper while keeping webhook endpoint management on the `Webhooks` service

Please read the v5 migration guide before upgrading: https://github.com/workos/workos-kotlin/blob/v5.0.0/docs/V5_MIGRATION_GUIDE.md

## [4.25.0](https://github.com/workos/workos-kotlin/compare/v4.24.0...v4.25.0) (2026-04-30)


### Features

* Add external_id to User model ([#371](https://github.com/workos/workos-kotlin/issues/371)) ([6355ffc](https://github.com/workos/workos-kotlin/commit/6355ffc0bad787eab90ee9924699883be09405b5))

## [4.24.0](https://github.com/workos/workos-kotlin/compare/v4.23.0...v4.24.0) (2026-04-30)


### Features

* Add `user` to organization membership response ([#369](https://github.com/workos/workos-kotlin/issues/369)) ([de6e1c4](https://github.com/workos/workos-kotlin/commit/de6e1c4f19410afa207aefeec29333db746a3b04))
* Add Authorization (FGA) API endpoints ([#353](https://github.com/workos/workos-kotlin/issues/353)) ([23fdabd](https://github.com/workos/workos-kotlin/commit/23fdabdd3e0af24b69e5c759ae863df77858ebee))
* Add custom_attributes field to OrganizationMembership ([#306](https://github.com/workos/workos-kotlin/issues/306)) ([7e4643e](https://github.com/workos/workos-kotlin/commit/7e4643ebb5f0f462ae9e0c9b30206ceca0e9fc29))
* Add email field to DirectoryUser ([#321](https://github.com/workos/workos-kotlin/issues/321)) ([f6defcb](https://github.com/workos/workos-kotlin/commit/f6defcb72d498bc564ab0b103b34a62a4cb289a3))
* Add missing event models, types, and tests ([#347](https://github.com/workos/workos-kotlin/issues/347)) ([9f1ec27](https://github.com/workos/workos-kotlin/commit/9f1ec27f9f4f723a5af34de53d28c90e6311511c))
* add organization_id to OrganizationDomain model ([#350](https://github.com/workos/workos-kotlin/issues/350)) ([a261a3e](https://github.com/workos/workos-kotlin/commit/a261a3efa6773bf3bcc27ebe3234b23b8fee841f))
* add release-please for automated releases ([#322](https://github.com/workos/workos-kotlin/issues/322)) ([087273f](https://github.com/workos/workos-kotlin/commit/087273f10a4b89bd6261f2f786ae18b2a8d0d53c))
* Add resourceExternalId optional filter param for listAuthorizationResources ([#368](https://github.com/workos/workos-kotlin/issues/368)) ([2219cf6](https://github.com/workos/workos-kotlin/commit/2219cf65024422ee1c7886a3fe6f670c3d81d0fe))
* **user-management:** add directoryManaged to OrganizationMembership ([#336](https://github.com/workos/workos-kotlin/issues/336)) ([b0ad0d3](https://github.com/workos/workos-kotlin/commit/b0ad0d3f8d7579733c9eea78393317618528037c))


### Bug Fixes

* Add missing portal intents ([#345](https://github.com/workos/workos-kotlin/issues/345)) ([912e64d](https://github.com/workos/workos-kotlin/commit/912e64d25f98c49b0b3b725e7b2095fb557d9ce3))
* Add organization domain verification webhook events ([#346](https://github.com/workos/workos-kotlin/issues/346)) ([f92ac24](https://github.com/workos/workos-kotlin/commit/f92ac24dc63b5fe9501e9e58398db5dea98027ef))
* Make UserUpdated extend User for dsync.user.updated events ([#334](https://github.com/workos/workos-kotlin/issues/334)) ([7b1782f](https://github.com/workos/workos-kotlin/commit/7b1782f59b4fb0d3d5b58c7740f5c54252acfb01))
* remove @JsonCreator from all-default-param classes for Jackson 2.21.x compatibility ([#354](https://github.com/workos/workos-kotlin/issues/354)) ([118d1b3](https://github.com/workos/workos-kotlin/commit/118d1b382ef7a9e5f053f936814ec50c7374d68d))
* Remove extractVersion from matchUpdateTypes rules ([#366](https://github.com/workos/workos-kotlin/issues/366)) ([581225c](https://github.com/workos/workos-kotlin/commit/581225c304328d5529cf4a42d3ba9a51adec1c38))
* serialize list query params as comma-separated lowercase values ([#355](https://github.com/workos/workos-kotlin/issues/355)) ([f62826c](https://github.com/workos/workos-kotlin/commit/f62826cf30d0d8863c23f2f1dedc858bde7c81c5))
* update renovate rules ([#319](https://github.com/workos/workos-kotlin/issues/319)) ([740b5fa](https://github.com/workos/workos-kotlin/commit/740b5fa7a942fa39185c66cc1eafeb8a3ade5fff))
* use explicit JsonCreator.Mode.PROPERTIES for Jackson 2.21.0 compatibility ([#348](https://github.com/workos/workos-kotlin/issues/348)) ([52aed90](https://github.com/workos/workos-kotlin/commit/52aed907ee95a93ea61ba54698aaca153fc03580))

## [4.23.0](https://github.com/workos/workos-kotlin/compare/workos-v4.22.0...workos-v4.23.0) (2026-04-23)


### Features

* Add resourceExternalId optional filter param for listAuthorizationResources ([#368](https://github.com/workos/workos-kotlin/issues/368)) ([2219cf6](https://github.com/workos/workos-kotlin/commit/2219cf65024422ee1c7886a3fe6f670c3d81d0fe))


### Bug Fixes

* Remove extractVersion from matchUpdateTypes rules ([#366](https://github.com/workos/workos-kotlin/issues/366)) ([581225c](https://github.com/workos/workos-kotlin/commit/581225c304328d5529cf4a42d3ba9a51adec1c38))

## [4.22.0](https://github.com/workos/workos-kotlin/compare/workos-v4.21.0...workos-v4.22.0) (2026-04-08)


### Features

* Add Authorization (FGA) API endpoints ([#353](https://github.com/workos/workos-kotlin/issues/353)) ([23fdabd](https://github.com/workos/workos-kotlin/commit/23fdabdd3e0af24b69e5c759ae863df77858ebee))
* add organization_id to OrganizationDomain model ([#350](https://github.com/workos/workos-kotlin/issues/350)) ([a261a3e](https://github.com/workos/workos-kotlin/commit/a261a3efa6773bf3bcc27ebe3234b23b8fee841f))


### Bug Fixes

* remove @JsonCreator from all-default-param classes for Jackson 2.21.x compatibility ([#354](https://github.com/workos/workos-kotlin/issues/354)) ([118d1b3](https://github.com/workos/workos-kotlin/commit/118d1b382ef7a9e5f053f936814ec50c7374d68d))
* serialize list query params as comma-separated lowercase values ([#355](https://github.com/workos/workos-kotlin/issues/355)) ([f62826c](https://github.com/workos/workos-kotlin/commit/f62826cf30d0d8863c23f2f1dedc858bde7c81c5))

## [4.21.0](https://github.com/workos/workos-kotlin/compare/workos-v4.20.0...workos-v4.21.0) (2026-03-26)


### Features

* Add missing event models, types, and tests ([#347](https://github.com/workos/workos-kotlin/issues/347)) ([9f1ec27](https://github.com/workos/workos-kotlin/commit/9f1ec27f9f4f723a5af34de53d28c90e6311511c))


### Bug Fixes

* Add organization domain verification webhook events ([#346](https://github.com/workos/workos-kotlin/issues/346)) ([f92ac24](https://github.com/workos/workos-kotlin/commit/f92ac24dc63b5fe9501e9e58398db5dea98027ef))
* use explicit JsonCreator.Mode.PROPERTIES for Jackson 2.21.0 compatibility ([#348](https://github.com/workos/workos-kotlin/issues/348)) ([52aed90](https://github.com/workos/workos-kotlin/commit/52aed907ee95a93ea61ba54698aaca153fc03580))

## [4.20.0](https://github.com/workos/workos-kotlin/compare/workos-v4.19.1...workos-v4.20.0) (2026-03-24)


### Features

* **user-management:** add directoryManaged to OrganizationMembership ([#336](https://github.com/workos/workos-kotlin/issues/336)) ([b0ad0d3](https://github.com/workos/workos-kotlin/commit/b0ad0d3f8d7579733c9eea78393317618528037c))


### Bug Fixes

* Add missing portal intents ([#345](https://github.com/workos/workos-kotlin/issues/345)) ([912e64d](https://github.com/workos/workos-kotlin/commit/912e64d25f98c49b0b3b725e7b2095fb557d9ce3))

## [4.19.1](https://github.com/workos/workos-kotlin/compare/workos-v4.19.0...workos-v4.19.1) (2026-03-04)


### Bug Fixes

* Make UserUpdated extend User for dsync.user.updated events ([#334](https://github.com/workos/workos-kotlin/issues/334)) ([7b1782f](https://github.com/workos/workos-kotlin/commit/7b1782f59b4fb0d3d5b58c7740f5c54252acfb01))

## [4.19.0](https://github.com/workos/workos-kotlin/compare/workos-v4.18.1...workos-v4.19.0) (2026-02-26)


### Features

* Add custom_attributes field to OrganizationMembership ([#306](https://github.com/workos/workos-kotlin/issues/306)) ([7e4643e](https://github.com/workos/workos-kotlin/commit/7e4643ebb5f0f462ae9e0c9b30206ceca0e9fc29))
* Add email field to DirectoryUser ([#321](https://github.com/workos/workos-kotlin/issues/321)) ([f6defcb](https://github.com/workos/workos-kotlin/commit/f6defcb72d498bc564ab0b103b34a62a4cb289a3))
* add release-please for automated releases ([#322](https://github.com/workos/workos-kotlin/issues/322)) ([087273f](https://github.com/workos/workos-kotlin/commit/087273f10a4b89bd6261f2f786ae18b2a8d0d53c))


### Bug Fixes

* update renovate rules ([#319](https://github.com/workos/workos-kotlin/issues/319)) ([740b5fa](https://github.com/workos/workos-kotlin/commit/740b5fa7a942fa39185c66cc1eafeb8a3ade5fff))
