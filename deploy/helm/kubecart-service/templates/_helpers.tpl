{{- define "kubecart-service.fullname" -}}
{{- default .Release.Name .Values.fullnameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "kubecart-service.selectorLabels" -}}
app.kubernetes.io/name: {{ include "kubecart-service.fullname" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{- define "kubecart-service.labels" -}}
helm.sh/chart: {{ printf "%s-%s" .Chart.Name .Chart.Version }}
{{ include "kubecart-service.selectorLabels" . }}
app.kubernetes.io/version: {{ .Values.image.tag | quote }}
app.kubernetes.io/part-of: kubecart
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end }}

{{- define "kubecart-service.image" -}}
{{- $repository := required "image.repository is required" .Values.image.repository }}
{{- $tag := required "image.tag is required" .Values.image.tag }}
{{- printf "%s:%s" $repository $tag }}
{{- end }}
