package nl.komenzie.pms.common.api

import jakarta.ws.rs.core.Response

/** 201 Created with the new resource as body. */
fun created(body: Any): Response = Response.status(Response.Status.CREATED).entity(body).build()
