output "resource_group" {
  value = {
    id       = azurerm_resource_group.foundation.id
    name     = azurerm_resource_group.foundation.name
    location = azurerm_resource_group.foundation.location
  }
}

output "vnet_id" {
  value = azurerm_virtual_network.foundation.id
}

output "aks_nodes_subnet_id" {
  description = "Use as the AKS node pool vnet_subnet_id when adding the cluster later."
  value       = azurerm_subnet.aks_nodes.id
}

output "acr" {
  description = "Null until create_acr is enabled."
  value = var.create_acr ? {
    id           = azurerm_container_registry.foundation[0].id
    login_server = azurerm_container_registry.foundation[0].login_server
  } : null
}