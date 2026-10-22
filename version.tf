terraform {
  required_version = ">= 1.9.0, < 2.0.0"

  required_providers { // Used to call the provider to create and manage resource in Azure
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 4.56.0"
    }
  }
}