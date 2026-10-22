locals {
  name = "${var.project}-${var.environment}"
  tags = merge(var.tags, {
    project     = var.project
    environment = var.environment
    owner       = var.owner
    managed_by  = "terraform"
  })
}

resource "azurerm_resource_group" "foundation" {
  name     = "rg-${local.name}"
  location = var.location
  tags     = local.tags

  lifecycle {
    precondition {
      condition     = terraform.workspace == var.environment
      error_message = "Select the workspace matching environment before planning or applying."
    }
  }
}

resource "azurerm_virtual_network" "foundation" {
  name                = "vnet-${local.name}"
  resource_group_name = azurerm_resource_group.foundation.name
  location            = azurerm_resource_group.foundation.location
  address_space       = [var.vnet_cidr]
  tags                = local.tags
}

resource "azurerm_subnet" "aks_nodes" {
  name                 = "snet-aks-nodes"
  resource_group_name  = azurerm_resource_group.foundation.name
  virtual_network_name = azurerm_virtual_network.foundation.name
  address_prefixes     = [cidrsubnet(var.vnet_cidr, 4, 0)]
}

resource "azurerm_container_registry" "foundation" {
  count = var.create_acr ? 1 : 0

  name                = var.acr_name
  resource_group_name = azurerm_resource_group.foundation.name
  location            = azurerm_resource_group.foundation.location
  sku                 = "Basic"
  admin_enabled       = true
  tags                = local.tags

  lifecycle {
    precondition {
      condition     = var.acr_name != null
      error_message = "Set a globally unique ACR name when create_acr = true."
    }
  }
}

resource "azurerm_role_assignment" "groups" {
  for_each = var.group_roles

  scope                = azurerm_resource_group.foundation.id
  role_definition_name = each.value.role
  principal_id         = each.value.object_id
  principal_type       = "Group"
}