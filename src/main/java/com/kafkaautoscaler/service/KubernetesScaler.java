package com.kafkaautoscaler.service;

import com.kafkaautoscaler.model.ServiceConfig;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.apps.DeploymentBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientException;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class KubernetesScaler {
    
    @Inject
    KubernetesClient kubernetesClient;
    
    @Inject
    ConfigurationService configurationService;
    
    public boolean scaleDeployment(ServiceConfig serviceConfig, int targetReplicas) {
        String namespace = serviceConfig.getNamespace() != null 
            ? serviceConfig.getNamespace() 
            : "default";
        String deploymentName = serviceConfig.getDeploymentName();
        
        try {
            // Get current deployment
            Deployment deployment = kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(deploymentName)
                .get();
            
            if (deployment == null) {
                Log.errorf("Deployment %s not found in namespace %s", deploymentName, namespace);
                return false;
            }
            
            // Get current replicas
            Integer currentReplicas = deployment.getSpec().getReplicas();
            if (currentReplicas == null) {
                currentReplicas = 1;
            }
            
            if (currentReplicas == targetReplicas) {
                Log.debugf("Deployment %s already has %d replicas", deploymentName, targetReplicas);
                return true;
            }
            
            // Check cooldown
            boolean isScaleUp = targetReplicas > currentReplicas;
            if (!configurationService.canScale(serviceConfig.getName(), isScaleUp)) {
                Log.infof("Skipping scale for %s due to cooldown period", deploymentName);
                return false;
            }
            
            // Scale the deployment
            kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(deploymentName)
                .scale(targetReplicas);
            
            Log.infof("Scaled deployment %s from %d to %d replicas", 
                deploymentName, currentReplicas, targetReplicas);
            
            // Record scaling time
            configurationService.recordScaling(serviceConfig.getName());
            
            return true;
        } catch (KubernetesClientException e) {
            Log.errorf(e, "Failed to scale deployment %s in namespace %s: %s", 
                deploymentName, namespace, e.getMessage());
            return false;
        } catch (Exception e) {
            Log.errorf(e, "Unexpected error scaling deployment %s", deploymentName);
            return false;
        }
    }
    
    public int getCurrentReplicas(ServiceConfig serviceConfig) {
        String namespace = serviceConfig.getNamespace() != null 
            ? serviceConfig.getNamespace() 
            : "default";
        String deploymentName = serviceConfig.getDeploymentName();
        
        try {
            Deployment deployment = kubernetesClient.apps().deployments()
                .inNamespace(namespace)
                .withName(deploymentName)
                .get();
            
            if (deployment != null && deployment.getSpec() != null) {
                Integer replicas = deployment.getSpec().getReplicas();
                return replicas != null ? replicas : 1;
            }
        } catch (KubernetesClientException e) {
            Log.errorf(e, "Failed to get current replicas for deployment %s", deploymentName);
        }
        
        return 1;
    }
}

