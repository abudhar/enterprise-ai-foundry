package com.abudhar.foundry.core;

import com.abudhar.foundry.core.FoundryModels.WorkflowStep;

import java.util.List;

/**
 * Compiles derived SDD workflow steps into valid, Camunda-importable BPMN 2.0 XML.
 */
public class BpmnCompiler {

    public String compile(String title, List<WorkflowStep> steps) {
        String processId = "Process_" + title.replaceAll("[^a-zA-Z0-9]", "_");
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<bpmn:definitions xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" ")
           .append("id=\"Definitions_").append(processId).append("\" ")
           .append("targetNamespace=\"http://abudhar.dev/foundry/bpmn\">\n");
        xml.append("  <bpmn:process id=\"").append(processId).append("\" name=\"")
           .append(esc(title)).append("\" isExecutable=\"true\">\n");

        xml.append("    <bpmn:startEvent id=\"Start_1\" name=\"Start\"/>\n");
        String prev = "Start_1";
        int flow = 1;

        for (WorkflowStep step : steps) {
            String nodeId = "Node_" + step.id().replaceAll("[^a-zA-Z0-9_]", "_");
            String tag = switch (step.kind()) {
                case "USER" -> "bpmn:userTask";
                case "GATEWAY" -> "bpmn:exclusiveGateway";
                default -> "bpmn:serviceTask";
            };
            xml.append("    <").append(tag).append(" id=\"").append(nodeId)
               .append("\" name=\"").append(esc(step.name())).append("\"/>\n");
            xml.append("    <bpmn:sequenceFlow id=\"Flow_").append(flow++)
               .append("\" sourceRef=\"").append(prev).append("\" targetRef=\"").append(nodeId).append("\"/>\n");
            prev = nodeId;
        }

        xml.append("    <bpmn:endEvent id=\"End_1\" name=\"Complete\"/>\n");
        xml.append("    <bpmn:sequenceFlow id=\"Flow_").append(flow)
           .append("\" sourceRef=\"").append(prev).append("\" targetRef=\"End_1\"/>\n");
        xml.append("  </bpmn:process>\n");
        xml.append("</bpmn:definitions>\n");
        return xml.toString();
    }

    private String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
