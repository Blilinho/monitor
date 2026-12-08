package br.unitins.top1.resource;

import static br.unitins.top1.model.CustomerAccount.Role.CUSTOMER;

import java.util.List;
import java.util.UUID;

import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.jboss.logging.Logger;

import br.unitins.top1.dto.CheckoutDTO;
import br.unitins.top1.dto.CheckoutDTO.Order;
import br.unitins.top1.dto.StoreAccountDTO.*;
import br.unitins.top1.dto.StoreProductDTO;
import br.unitins.top1.security.StoreAccess;
import br.unitins.top1.service.CheckoutService;
import br.unitins.top1.service.StoreAccountService;
import br.unitins.top1.service.StoreCatalogService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@Path("/store/me")
@StoreAccess(CUSTOMER)
@SecurityRequirement(name = "storeBearer")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class StoreCustomerResource {

    private static final Logger LOG = Logger.getLogger(StoreCustomerResource.class);

    @Inject
    StoreAccountService accounts;

    @Inject
    StoreCatalogService catalog;

    @Inject
    CheckoutService checkout;

    @Context
    SecurityContext security;

    @PUT
    public Profile update(@NotNull @Valid ProfileInput input) {
        Profile profile = accounts.update(accountId(), input);
        LOG.info("Perfil atualizado");
        return profile;
    }

    @GET
    @Path("/addresses")
    public List<Address> addresses() {
        LOG.debug("Consulta de endereços solicitada");
        return accounts.addresses(accountId());
    }

    @POST
    @Path("/addresses")
    public Response addAddress(@NotNull @Valid AddressInput input) {
        Address address = accounts.addAddress(accountId(), input);
        LOG.info("Endereço cadastrado");
        return Response.status(Response.Status.CREATED).entity(address).build();
    }

    @GET
    @Path("/wishlist")
    public List<StoreProductDTO> wishlist() {
        LOG.debug("Consulta à lista de desejos solicitada");
        return catalog.wishlist(accountId());
    }

    @PUT
    @Path("/wishlist/{id}")
    public Response addWish(@PathParam("id") @Positive Long id) {
        catalog.addWish(accountId(), id);
        LOG.info("Inclusão na lista de desejos concluída");
        return Response.noContent().build();
    }

    @DELETE
    @Path("/wishlist/{id}")
    public Response removeWish(@PathParam("id") @Positive Long id) {
        catalog.removeWish(accountId(), id);
        LOG.info("Remoção da lista de desejos concluída");
        return Response.noContent().build();
    }

    @POST
    @Path("/orders")
    public Response purchase(@HeaderParam("Idempotency-Key") String requestKey, @NotNull @Valid CheckoutDTO input) {
        CheckoutService.Purchase result = checkout.place(accountId(), parseKey(requestKey), input);
        LOG.info(result.created() ? "Pedido registrado" : "Pedido existente retornado");
        return Response.status(result.created() ? Response.Status.CREATED : Response.Status.OK)
                .entity(result.order()).build();
    }

    @GET
    @Path("/orders")
    public List<Order> orderHistory() {
        LOG.debug("Consulta ao histórico de compras solicitada");
        return checkout.history(accountId());
    }

    private Long accountId() {
        return Long.valueOf(security.getUserPrincipal().getName());
    }

    private UUID parseKey(String value) {
        if (value != null) {
            try {
                UUID key = UUID.fromString(value);
                if (key.toString().equalsIgnoreCase(value)) {
                    return key;
                }
            } catch (IllegalArgumentException exception) {
                throw new BadRequestException("Idempotency-Key must be a UUID");
            }
        }
        throw new BadRequestException("Idempotency-Key must be a UUID");
    }
}
