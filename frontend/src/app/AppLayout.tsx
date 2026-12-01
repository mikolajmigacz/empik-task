import { AppBar, Box, Button, Container, Toolbar, Typography } from '@mui/material'
import { Link as RouterLink, Outlet } from 'react-router-dom'

export function AppLayout() {
  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
      <AppBar
        position="sticky"
        color="inherit"
        elevation={0}
        sx={{ borderBottom: 1, borderColor: 'divider', bgcolor: 'background.paper' }}
      >
        <Toolbar sx={{ gap: 2, minHeight: 56 }}>
          <Typography
            component={RouterLink}
            to="/products"
            variant="h2"
            color="text.primary"
            sx={{ flexGrow: 1, textDecoration: 'none' }}
          >
            Product catalog
          </Typography>
          <Button component={RouterLink} to="/products/new" variant="contained" color="primary">
            Add product
          </Button>
        </Toolbar>
      </AppBar>
      <Container maxWidth="lg" sx={{ py: 3 }}>
        <Outlet />
      </Container>
    </Box>
  )
}
