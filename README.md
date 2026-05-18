# ⚠️ Deprecated

This repository has been migrated into the [kenstott/calcite](https://github.com/kenstott/calcite) monorepo.

**Use `jdbc:sharepoint:` from the `sharepoint-list` module in kenstott/calcite instead.**

This repo is archived and no longer maintained.

## Migration

The driver is now at:
```
org.apache.calcite.adapter.sharepoint.SharePointListDriver
```

JDBC URL: `jdbc:sharepoint:siteUrl=https://tenant.sharepoint.com/sites/mysite;authType=CLIENT_CREDENTIALS;clientId=...;clientSecret=...;tenantId=...`

