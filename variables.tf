variable "tenant_id" {
  description = "Existing Microsoft Entra tenant ID. This configuration don't create a new tenant."
  type        = string
  validation {
    condition     = can(regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$", var.tenant_id))
    error_message = "tenant_id must be a UUID."
  }
}

variable "subscription_id" {
  description = "Existing subscription associated with tenant_id."
  type        = string

  validation {
    condition     = can(regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$", var.subscription_id))
    error_message = "subscription_id must be a UUID."

  }
}

variable "project" {
  description = "Short project name used in resource names."
  type        = string
  default     = "aresa"

  validation {
    condition     = can(regex("^[a-z][a-z0-9-]{1,19}$", var.project))
    error_message = "Use 2 - 20 lowercase letters, numbers, digits or hyphens; start with a letter."

  }
}

variable "environment" {
  type        = string
  description = "Environment name used in resource names. It must match the selected Terraform workspace."

  validation {
    condition     = contains(["prod"], var.environment)
    error_message = "Choose a valid environment name."
  }
}

variable "location" {
  type        = string
  description = "Azure region; verify availability and quota before creating AKS later."
  default     = "southeastasia"
}

variable "owner" {
  type        = string
  description = "Team or contact responsible for the resources."

  validation {
    condition     = length(trimspace(var.owner)) > 0
    error_message = "Owner cannot be empty."
  }
}

variable "vnet_cidr" {
  type        = string
  description = "IPv4 network; avoid overlapping with other networks."
  default     = "10.20.0.0/16"

  validation {
    condition     = can(cidrnetmask(var.vnet_cidr)) && can(cidrsubnet(var.vnet_cidr, 8, 1))
    error_message = "Provide an IPv4 CIDR with enough space for subnetting (prefix <= /24)."
  }
}

variable "create_acr" {
  type        = bool
  description = "Create a billable Basic container registry when ready to store images."
  default     = false
}

variable "acr_name" {
  type        = string
  description = "Globally unique registry name, required when create_acr=true."
  default     = null

  validation {
    condition     = var.acr_name == null ? true : can(regex("^[a-z0-9]{5,50}$", var.acr_name))
    error_message = "ACR name must contain 5 to 50 lowercase letters and numbers only."
  }
}

variable "group_roles" {
  description = "Optional RBAC assignments for EXISTING Extra Groups, scoped to this resource group. Keys are stabe labels."
  type = map(object({
    object_id = string
    role      = string
  }))
  default = {}
  validation {
    condition = alltrue([
      for group in values(var.group_roles) :
      contains(["Reader", "Contributor"], group.role) &&
      can(regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$", group.object_id))
    ])
    error_message = "Each group needs a UUID object and a Reader or Contributor role."
  }
}

variable "tags" {
  type        = map(string)
  description = "Additional tags. Standard project/environment/owner/managed_by tags take precedence."
  default     = {}
}