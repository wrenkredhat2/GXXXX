package org.acme;

import org.apache.camel.builder.endpoint.EndpointRouteBuilder;
import org.apache.camel.component.infinispan.InfinispanConstants;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ftpIngress extends EndpointRouteBuilder {

    @Override
    public void configure() throws Exception {
        
        // 1. Consume from FTP Server using properties placeholders
        from(sftp("{{ftp.host}}:{{ftp.port}}/{{ftp.directory}}")
                .username("{{ftp.username}}")
                .password("{{ftp.password}}")
                .delete(true)                     // Deletes file from FTP after successful processing
                .include(".*\\.json")             // Only process JSON files (example)
                .delay("10s"))                    // Poll every 10 seconds
            
            .routeId("ftp-to-datagrid-route")
            .log("Received file ${header.CamelFileName} from SFTP")

            // 2. Prepare data for the Datagrid (Infinispan)
            // Datagrid expects a Key and a Value. Let's use the file name as the Key.
            .setHeader(InfinispanConstants.KEY, header("CamelFileName"))
            .setHeader(InfinispanConstants.VALUE, body())
            
            // 3. Send to Infinispan Datagrid
            // This puts the file content into a cache named 'myFilesCache'
            .to(infinispan("myFilesCache")
                    .operation(InfinispanConstants.PUT))
            
            .log("Successfully pushed ${header.CamelFileName} to Datagrid.");
    }
}