package br.unitins.top1.resource;

import java.util.List;
import java.util.Map;

import org.jboss.logging.Logger;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class RootResource {

    private static final Logger LOG = Logger.getLogger(RootResource.class);

    @GET
    public Map<String, Object> home() {
        LOG.debug("Consulta à raiz da API solicitada");
        return Map.of(
                "message", "Monitor E-Commerce Admin API is running",
                "endpoints", List.of(
                        "/brands",
                        "/features",
                        "/accessories",
                        "/monitors",
                        "/gaming-monitors",
                        "/professional-monitors",
                        "/store/products",
                        "/auth/login",
                        "/q/swagger-ui"));
    }
}
