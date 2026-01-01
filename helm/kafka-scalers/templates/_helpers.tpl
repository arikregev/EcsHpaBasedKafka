{{/*
Expand the name of the chart.
*/}}
{{- define "kafka-scalers.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Create a default fully qualified app name.
*/}}
{{- define "kafka-scalers.fullname" -}}
{{- if .Values.fullnameOverride }}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- $name := default .Chart.Name .Values.nameOverride }}
{{- if contains $name .Release.Name }}
{{- .Release.Name | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- printf "%s-%s" .Release.Name $name | trunc 63 | trimSuffix "-" }}
{{- end }}
{{- end }}
{{- end }}

{{/*
Create chart name and version as used by the chart label.
*/}}
{{- define "kafka-scalers.chart" -}}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Common labels
*/}}
{{- define "kafka-scalers.labels" -}}
helm.sh/chart: {{ include "kafka-scalers.chart" . }}
{{ include "kafka-scalers.selectorLabels" . }}
{{- if .Chart.AppVersion }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
{{- end }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end }}

{{/*
Selector labels
*/}}
{{- define "kafka-scalers.selectorLabels" -}}
app.kubernetes.io/name: {{ include "kafka-scalers.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{/*
Get namespace for a service
Takes service context and root context as parameters
Usage: {{ include "kafka-scalers.serviceNamespace" (dict "service" . "root" $) }}
*/}}
{{- define "kafka-scalers.serviceNamespace" -}}
{{- if .service.namespace }}
{{- .service.namespace }}
{{- else }}
{{- .root.Release.Namespace }}
{{- end }}
{{- end }}

{{/*
Get scaling behavior - default to "or" if not specified
*/}}
{{- define "kafka-scalers.scalingBehavior" -}}
{{- if .scalingBehavior }}
{{- .scalingBehavior }}
{{- else }}
{{- "or" }}
{{- end }}
{{- end }}

