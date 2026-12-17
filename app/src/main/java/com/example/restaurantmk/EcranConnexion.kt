
package com.example.restaurantmk

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff

@Composable
fun EcranConnexion(
    onConnexionReussie: () -> Unit,
    onAllerInscription: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var motDePasse by remember { mutableStateOf("") }
    var motDePasseVisible by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var chargement by remember { mutableStateOf(false) }

    val orange = Color(0xFFFF8A36)
    val blanc = Color.White

    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        // Image de fond
        Image(
            painter = painterResource(id = R.drawable.fondrestaurant),
            contentDescription = "Restaurant MK",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Voile sombre
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // En-tête : icône du restaurant
            Icon(
                imageVector = Icons.Outlined.Restaurant,
                contentDescription = "Restaurant MK",
                tint = orange,
                modifier = Modifier.size(42.dp)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "RESTAURANT MK",
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = blanc,
                letterSpacing = 2.sp
            )

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .width(55.dp)
                    .height(4.dp)
                    .background(orange, RoundedCornerShape(10.dp))
            )

            Spacer(Modifier.height(30.dp))

            // Titre
            Text(
                text = "Bienvenue !",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = blanc
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Connectez-vous pour continuer.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.85f)
            )

            Spacer(Modifier.height(30.dp))

            // Adresse e-mail
            Text(
                text = "Adresse e-mail",
                color = blanc,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Email,
                        contentDescription = "Adresse e-mail",
                        tint = orange
                    )
                },
                placeholder = {
                    Text(
                        "Entrez votre adresse e-mail",
                        color = blanc.copy(alpha = 0.55f)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = blanc,
                    unfocusedTextColor = blanc,
                    focusedBorderColor = orange,
                    unfocusedBorderColor = blanc.copy(alpha = 0.65f),
                    cursorColor = orange,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )

            Spacer(Modifier.height(20.dp))

            // Mot de passe
            Text(
                text = "Mot de passe",
                color = blanc,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = motDePasse,
                onValueChange = { motDePasse = it },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Mot de passe",
                        tint = orange
                    )
                },
                placeholder = {
                    Text(
                        "Entrez votre mot de passe",
                        color = blanc.copy(alpha = 0.55f)
                    )
                },
                visualTransformation = if (motDePasseVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            motDePasseVisible = !motDePasseVisible
                        }
                    ) {
                        Icon(
                            imageVector = if (motDePasseVisible) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = if (motDePasseVisible) {
                                "Masquer le mot de passe"
                            } else {
                                "Afficher le mot de passe"
                            },
                            tint = blanc
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = blanc,
                    unfocusedTextColor = blanc,
                    focusedBorderColor = orange,
                    unfocusedBorderColor = blanc.copy(alpha = 0.65f),
                    cursorColor = orange,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )

            Spacer(Modifier.height(28.dp))

            // Bouton connexion
            Button(
                onClick = {
                    if (email.isBlank() || motDePasse.isBlank()) {
                        message = "Veuillez remplir tous les champs."
                    } else {
                        chargement = true
                        message = ""

                        connecterCompte(
                            email.trim(),
                            motDePasse
                        ) { succes, resultat ->

                            chargement = false
                            message = resultat

                            if (succes) {
                                onConnexionReussie()
                            }
                        }
                    }
                },
                enabled = !chargement,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = orange,
                    disabledContainerColor = orange.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (chargement)
                        "Connexion en cours..."
                    else
                        "SE CONNECTER",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            // Message
            if (message.isNotEmpty()) {
                Spacer(Modifier.height(15.dp))

                Text(
                    text = message,
                    color = if (message.contains("réussie"))
                        Color(0xFF81C784)
                    else
                        Color(0xFFFF8A80),
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(22.dp))

            // Lien inscription
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Pas encore de compte ?",
                    color = blanc.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )

                TextButton(
                    onClick = onAllerInscription,
                    contentPadding = PaddingValues(start = 4.dp)
                ) {
                    Text(
                        text = "S'inscrire",
                        color = orange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
