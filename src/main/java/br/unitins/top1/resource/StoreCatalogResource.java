package br.unitins.top1.resource;

import java.util.List;

import org.jboss.logging.Logger;

import br.unitins.top1.dto.StoreProductDTO;
import br.unitins.top1.service.StoreCatalogService;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/store/products")
@Produces(MediaType.APPLICATION_JSON)
public class StoreCatalogResource {

    private static final Logger LOG = Logger.getLogger(StoreCatalogResource.class);

    @Inject
    StoreCatalogService catalog;

    @GET
    public List<StoreProductDTO> search(@QueryParam("name") @Size(max = 100) String name) {
        LOG.debug("Busca no catálogo solicitada");
        return catalog.search(name);
    }

    @GET
    @Path("/{id}")
    public StoreProductDTO product(@PathParam("id") @Positive Long id) {
        LOG.debug("Consulta de produto por ID solicitada");
        return catalog.product(id);
    }
}
